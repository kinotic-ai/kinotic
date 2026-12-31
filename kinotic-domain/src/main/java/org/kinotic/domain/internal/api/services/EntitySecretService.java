package org.kinotic.domain.internal.api.services;

import co.elastic.clients.elasticsearch.core.SearchRequest;
import co.elastic.clients.elasticsearch.core.bulk.BulkOperation;
import co.elastic.clients.elasticsearch.core.mget.MultiGetOperation;
import co.elastic.clients.elasticsearch.core.search.Hit;
import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.persistence.EntityDescriptor;
import org.kinotic.domain.api.services.SecretStorageService;
import org.kinotic.domain.internal.api.model.EntitySecretReference;
import org.kinotic.domain.internal.api.model.EntitySecretWrite;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Keeps the secret storage in step with the documents of the entities that hold secrets. A document carries a
 * reference where a secret belongs, and each value is stored under a reference of its own, so a write that fails
 * leaves the secrets its documents hold as they were. The secrets a write leaves no document referring to are
 * deleted.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EntitySecretService {

    private static final int DELETE_PAGE_SIZE = 500;

    private final CrudServiceTemplate crudServiceTemplate;
    private final SecretStorageService secretStorageService;

    /**
     * The secret storage scope an entity's secrets are held under.
     */
    static String scope(EntityDescriptor entity) {
        return "entity:" + entity.id();
    }

    /**
     * Stores the secrets a write gives, runs the write, and deletes the secrets its documents no longer refer to.
     *
     * @param entity    an entity that holds secrets
     * @param write     what the write does to its documents' secrets
     * @param operation writes the documents
     * @return a future with the outcome of {@code operation}, which fails before the write runs when a reference
     *         it carries over is not one its document holds
     */
    public <T> Future<T> write(EntityDescriptor entity, EntitySecretWrite write, Supplier<Future<T>> operation) {
        return findReferences(entity, write.documents()).compose(held -> {
            Validate.isTrue(held.containsAll(write.kept()),
                            "A secret of %s was given as a reference its record does not hold; read the record again, "
                                    + "or give the secret's value", entity.name());

            Set<EntitySecretReference> candidates = new HashSet<>(held);
            candidates.addAll(write.values().keySet());

            return store(entity, write.values())
                    .compose(v -> operation.get())
                    .transform(outcome -> deleteUnreferenced(entity, write.documents(), candidates)
                            // the write has its outcome by now, which a secret left behind does not change
                            .onFailure(error -> log.warn("Could not delete the secrets a write of entity {} left unreferenced",
                                                         entity.id(), error))
                            .transform(deleted -> outcome.succeeded() ? Future.succeededFuture(outcome.result())
                                                                      : Future.failedFuture(outcome.cause())));
        });
    }

    /**
     * Deletes documents of an entity and the secrets they hold. A failure leaves the documents it did not reach with
     * their secrets, and a call repeated after one deletes those.
     *
     * @param entity an entity that holds secrets
     * @param query  adds the query that selects the documents, none of which selects them all
     */
    public Future<Void> deleteDocuments(EntityDescriptor entity, Consumer<SearchRequest.Builder> query) {
        return crudServiceTemplate.<Map, Hit<Map>>search(entity.itemIndex(),
                                                         Pageable.ofSize(DELETE_PAGE_SIZE),
                                                         Map.class,
                                                         builder -> {
                                                             query.accept(builder);
                                                             builder.source(source -> source.fetch(false))
                                                                    .seqNoPrimaryTerm(true)
                                                                    // storage that is already gone holds no documents
                                                                    .ignoreUnavailable(true);
                                                         },
                                                         hit -> hit)
                                  .compose(page -> page.getContent().isEmpty()
                                          ? Future.succeededFuture()
                                          : deletePage(entity, page.getContent()).compose(v -> deleteDocuments(entity, query)));
    }

    private Future<Void> deletePage(EntityDescriptor entity, List<Hit<Map>> hits) {
        List<MultiGetOperation> documents = hits.stream()
                                                .map(hit -> document(entity, hit.id(), hit.routing()))
                                                .toList();
        // conditional on what the search read, so a document changed since fails the request as it does a delete by query
        List<BulkOperation> deletes = hits.stream()
                                          .map(hit -> BulkOperation.of(b -> b.delete(d -> d.index(entity.itemIndex())
                                                                                           .id(hit.id())
                                                                                           .routing(hit.routing())
                                                                                           .ifSeqNo(hit.seqNo())
                                                                                           .ifPrimaryTerm(hit.primaryTerm()))))
                                          .toList();
        return write(entity, EntitySecretWrite.deletionOf(documents), () -> crudServiceTemplate.bulk(deletes))
                // the next page's search must not find these documents again
                .compose(v -> crudServiceTemplate.syncIndex(entity.itemIndex()));
    }

    /**
     * Addresses one of an entity's documents.
     *
     * @param routing the document's tenant, or null for an entity whose documents belong to none
     */
    public static MultiGetOperation document(EntityDescriptor entity, String documentId, String routing) {
        return MultiGetOperation.of(b -> b.index(entity.itemIndex()).id(documentId).routing(routing));
    }

    private Future<Void> store(EntityDescriptor entity, Map<EntitySecretReference, String> values) {
        return values.isEmpty()
                ? Future.succeededFuture()
                : secretStorageService.setSecrets(scope(entity),
                                                  values.entrySet()
                                                        .stream()
                                                        .collect(Collectors.toMap(entry -> entry.getKey().storageKey(),
                                                                                  Map.Entry::getValue)));
    }

    private Future<Void> deleteUnreferenced(EntityDescriptor entity,
                                            List<MultiGetOperation> documents,
                                            Set<EntitySecretReference> candidates) {
        return candidates.isEmpty()
                ? Future.succeededFuture()
                : findReferences(entity, documents).compose(held -> {
                    Set<String> unreferenced = candidates.stream()
                                                         .filter(candidate -> !held.contains(candidate))
                                                         .map(EntitySecretReference::storageKey)
                                                         .collect(Collectors.toSet());
                    return unreferenced.isEmpty() ? Future.succeededFuture()
                                                  : secretStorageService.deleteSecrets(scope(entity), unreferenced);
                });
    }

    // Read by id, which sees a document's latest write without waiting for an index refresh
    private Future<Set<EntitySecretReference>> findReferences(EntityDescriptor entity, List<MultiGetOperation> documents) {
        return crudServiceTemplate.<Map, Set<EntitySecretReference>>multiGet(
                                          documents,
                                          Map.class,
                                          builder -> builder.sourceIncludes(entity.secretPaths()),
                                          result -> {
                                              Set<EntitySecretReference> ret = new HashSet<>();
                                              collectReferences(result.id(), result.source(), ret);
                                              return ret;
                                          })
                                  .map(references -> references.stream().flatMap(Set::stream).collect(Collectors.toSet()));
    }

    // The source holds the secret fields alone, at any depth and within arrays
    private static void collectReferences(String documentId, Object source, Set<EntitySecretReference> references) {
        switch (source) {
            case Map<?, ?> object -> object.values().forEach(value -> collectReferences(documentId, value, references));
            case List<?> array -> array.forEach(value -> collectReferences(documentId, value, references));
            case String value when EntitySecretReference.isReference(value) ->
                    references.add(new EntitySecretReference(documentId, value));
            case null, default -> { }
        }
    }
}
