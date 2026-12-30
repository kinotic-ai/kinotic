package org.kinotic.domain.internal.api.repositories;

import co.elastic.clients.elasticsearch._types.Conflicts;
import co.elastic.clients.elasticsearch._types.Result;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.*;
import co.elastic.clients.elasticsearch.core.get.GetResult;
import co.elastic.clients.elasticsearch.core.mget.MultiGetOperation;
import io.vertx.core.Future;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.kinotic.core.api.crud.Identifiable;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;

import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Pure Elasticsearch CRUD over a single index. Knows nothing about authentication, organization
 * scoping, or any other business concern — it just maps typed CRUD calls onto the index
 * named in the constructor.
 * <p>
 * Each base CRUD method has a public no-arg form and a protected {@code Consumer<...Builder>}
 * overload that subclasses use to issue specialized queries without reaching for
 * {@link CrudServiceTemplate} directly.
 *
 * @param <T> the entity type managed by this repository
 */
@RequiredArgsConstructor
public abstract class AbstractRepository<T extends Identifiable<String>> {

    // how many times update reads and changes an entity that other writes keep landing on first
    private static final int UPDATE_ATTEMPTS = 5;

    protected final String indexName;
    @Getter
    protected final Class<T> type;
    protected final CrudServiceTemplate crudServiceTemplate;

    @PostConstruct
    public void verifyIndexExists() {
        crudServiceTemplate.verifyIndexExists(indexName);
    }

    public Future<Long> count() {
        return count(null);
    }

    /**
     * Counts documents with full builder access. Subclasses use this overload to issue
     * specialized count queries.
     */
    protected Future<Long> count(Consumer<CountRequest.Builder> builderConsumer) {
        return crudServiceTemplate.count(indexName, builderConsumer);
    }

    public Future<T> findById(String id) {
        return findById(id, null);
    }

    /**
     * The documents with the given ids that exist, in no particular order, read by a multi-get so a
     * document just written is seen.
     */
    public Future<List<T>> findAllById(Collection<String> ids) {
        return findAllById(ids, null);
    }

    /**
     * Reads the documents with the given ids with full builder access. Subclasses use this overload
     * to issue specialized multi-gets, such as one reading only some fields.
     */
    protected Future<List<T>> findAllById(Collection<String> ids, Consumer<MgetRequest.Builder> builderConsumer) {
        List<MultiGetOperation> operations = ids.stream()
                                                .map(id -> MultiGetOperation.of(op -> op.index(indexName).id(id)))
                                                .toList();
        return crudServiceTemplate.multiGet(operations, type, builderConsumer, null);
    }

    protected Future<T> findById(String id, Consumer<GetRequest.Builder> builderConsumer) {
        return crudServiceTemplate.findById(indexName, id, type, builderConsumer);
    }

    public Future<Void> deleteById(String id) {
        return deleteById(id, null);
    }

    protected Future<Void> deleteById(String id, Consumer<DeleteRequest.Builder> builderConsumer) {
        return crudServiceTemplate.deleteById(indexName, id, builderConsumer)
                                  .mapEmpty();
    }

    public Future<Void> deleteByIdSync(String id) {
        return deleteByIdSync(id, null);
    }

    protected Future<Void> deleteByIdSync(String id, Consumer<DeleteRequest.Builder> builderConsumer) {
        return crudServiceTemplate.deleteByIdSync(indexName, id, builderConsumer)
                                  .mapEmpty();
    }

    /**
     * Deletes the document {@code id} and emits whether this call deleted it: true for exactly one caller, however
     * many race for the same document, and false when the document was gone already. The deletion is visible to
     * search when the future completes, so a one-time grant found by a search is spent by the call that gets true.
     */
    public Future<Boolean> consume(String id) {
        return crudServiceTemplate.deleteByIdSync(indexName, id, null)
                                  .map(response -> response.result() == Result.Deleted);
    }

    /**
     * Deletes every document the query matches, visible to search when the future completes; a document another
     * writer changes while the request runs is skipped rather than failing the cascade. Subclasses use this
     * overload to cascade a deletion over the documents that name a deleted parent. The future fails when the
     * request timed out or could not delete a document it matched.
     */
    protected Future<Void> deleteByQuery(Consumer<DeleteByQueryRequest.Builder> builderConsumer) {
        return crudServiceTemplate.deleteByQuery(indexName, builder -> {
                                      builder.refresh(true).conflicts(Conflicts.Proceed);
                                      builderConsumer.accept(builder);
                                  })
                                  .compose(response -> {
                                      // The client hands back a response Elasticsearch answered with an error
                                      // status, as it does one that timed out or holds failures
                                      Future<Void> ret;
                                      if (Boolean.TRUE.equals(response.timedOut()) || !response.failures().isEmpty()) {
                                          ret = Future.failedFuture(new IllegalStateException(
                                                  "Delete by query on " + indexName + " left documents: timed out " + response.timedOut()
                                                          + ", failures " + response.failures()));
                                      } else {
                                          ret = Future.succeededFuture();
                                      }
                                      return ret;
                                  });
    }

    public Future<Page<T>> findAll(Pageable pageable) {
        return findAll(pageable, null);
    }

    /**
     * Issues a paginated search with full builder access. Subclasses use this overload to
     * issue specialized queries.
     */
    protected Future<Page<T>> findAll(Pageable pageable, Consumer<SearchRequest.Builder> builderConsumer) {
        return crudServiceTemplate.search(indexName, pageable, type, builderConsumer);
    }

    public Future<T> save(T value) {
        return save(value, null);
    }

    protected Future<T> save(T value, Consumer<IndexRequest.Builder<T>> builderConsumer) {
        return crudServiceTemplate.save(indexName, value.getId(), value, builderConsumer)
                                  .map(value);
    }

    public Future<T> saveSync(T value) {
        return saveSync(value, null);
    }

    protected Future<T> saveSync(T value, Consumer<IndexRequest.Builder<T>> builderConsumer) {
        return crudServiceTemplate.saveSync(indexName, value.getId(), value, builderConsumer)
                                  .map(value);
    }

    /**
     * Persists a new entity, failing if one with the same id already exists. Unlike {@link #save},
     * which overwrites, this fails with {@link org.kinotic.core.api.exceptions.AlreadyExistsException}
     * on an id collision — use it to enforce uniqueness on a caller-assigned id.
     */
    public Future<T> create(T value) {
        return crudServiceTemplate.create(indexName, value.getId(), value)
                                  .map(value);
    }

    /**
     * Persists a new entity like {@link #create}, additionally waiting for it to be visible
     * in search results before returning.
     */
    public Future<T> createSync(T value) {
        return createSync(value, null);
    }

    protected Future<T> createSync(T value, Consumer<IndexRequest.Builder<T>> builderConsumer) {
        return crudServiceTemplate.createSync(indexName, value.getId(), value, builderConsumer)
                                  .map(value);
    }

    /**
     * Applies {@code change} to the entity with the given id and stores the entity it returns, provided no other write
     * landed on the entity since it was read; when one did, the entity is read and changed again. Writers on any
     * number of servers that change the same entity this way never overwrite one another's changes.
     *
     * @param id     the entity's id
     * @param change the change to the entity as stored, which it is given {@code null} when none is; it may be applied
     *               more than once
     * @return the entity stored; fails when other writes kept landing first through every attempt
     */
    public Future<T> update(String id, Function<T, Future<T>> change) {
        return update(id, change, 1);
    }

    private Future<T> update(String id, Function<T, Future<T>> change, int attempt) {
        return crudServiceTemplate.findById(indexName, id, type, null, Function.<GetResult<T>>identity())
                .compose(read -> {
                    T current = read.found() ? read.source() : null;
                    return change.apply(current).compose(changed -> {
                        Future<IndexResponse> written = current != null
                                ? crudServiceTemplate.save(indexName, id, changed, b -> b.ifSeqNo(read.seqNo())
                                                                                         .ifPrimaryTerm(read.primaryTerm()))
                                : crudServiceTemplate.create(indexName, id, changed);
                        return written.map(changed);
                    });
                })
                .recover(error -> {
                    Future<T> ret;
                    if (!CrudServiceTemplate.isVersionConflict(error) && !(error instanceof AlreadyExistsException)) {
                        ret = Future.failedFuture(error);
                    } else if (attempt < UPDATE_ATTEMPTS) {
                        ret = update(id, change, attempt + 1);
                    } else {
                        ret = Future.failedFuture(new IllegalStateException(
                                type.getSimpleName() + " " + id + " kept changing through " + UPDATE_ATTEMPTS + " attempts to update it"));
                    }
                    return ret;
                });
    }

    public Future<Page<T>> search(String searchText, Pageable pageable) {
        if (searchText == null || searchText.isEmpty()) {
            return findAll(pageable);
        }
        return findAll(pageable, b -> b.q(searchText));
    }

    public Future<Void> syncIndex() {
        return crudServiceTemplate.syncIndex(indexName);
    }

    protected Query composeFilter(Query... filters) {
        return crudServiceTemplate.composeFilter(filters);
    }

    protected Query termFilter(String field, String value) {
        return crudServiceTemplate.termFilter(field, value);
    }

    protected Query termFilter(String field, boolean value) {
        return crudServiceTemplate.termFilter(field, value);
    }

    protected Query termFilter(String field, long value) {
        return crudServiceTemplate.termFilter(field, value);
    }

    protected Query termFilter(String field, double value) {
        return crudServiceTemplate.termFilter(field, value);
    }

    protected Query existsFilter(String field) {
        return crudServiceTemplate.existsFilter(field);
    }

    protected Query missingFilter(String field) {
        return crudServiceTemplate.missingFilter(field);
    }

    protected Future<T> findFirst(Consumer<SearchRequest.Builder> builderConsumer) {
        return crudServiceTemplate.findFirst(indexName, type, builderConsumer);
    }

}
