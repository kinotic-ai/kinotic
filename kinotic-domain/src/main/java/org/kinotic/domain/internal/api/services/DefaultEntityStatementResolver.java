package org.kinotic.domain.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.config.DomainPersistenceProperties;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.domain.api.model.persistence.EntityDescriptor;
import org.kinotic.domain.api.model.persistence.idl.decorators.MultiTenancyType;
import org.kinotic.domain.api.repositories.EntityDefinitionRepository;
import org.kinotic.domain.api.services.EntityStatementResolver;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.sql.domain.Statement;
import org.kinotic.sql.domain.WhereClause;
import org.kinotic.sql.domain.statements.AggregateStatement;
import org.kinotic.sql.domain.statements.DeleteStatement;
import org.kinotic.sql.domain.statements.InsertStatement;
import org.kinotic.sql.domain.statements.ReindexStatement;
import org.kinotic.sql.domain.statements.SelectStatement;
import org.kinotic.sql.domain.statements.UpdateStatement;
import org.kinotic.sql.executor.ParameterUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Created by Navíd Mitchell 🤝 Claude on 10/1/26.
 */
@Component
@RequiredArgsConstructor
public class DefaultEntityStatementResolver implements EntityStatementResolver {

    // A reindex script can redirect its writes to any index through ctx._index, ctx._id, ctx._routing or metadata().
    // Matched on the raw script text: Painless lexes the source as written and an identifier is plain ASCII, so ctx
    // and metadata can only be spelled literally. A name directly after a dot is a member, such as a source field.
    private static final Pattern SCRIPT_METADATA_ACCESS =
            Pattern.compile("(?<![.\\w])(?:ctx(?!\\.(?:_source|op)(?!\\w))|metadata)(?!\\w)");
    // the access a SCRIPT_METADATA_ACCESS match starts, with the member, index or call that follows it, to name in an error
    private static final Pattern SCRIPT_ACCESS_SHOWN = Pattern.compile("\\w+(?:\\s*\\??\\.\\s*\\w+|\\s*\\[[^\\]]*]|\\s*\\(\\s*\\))?");

    private final EntityDefinitionRepository entityDefinitionRepository;
    private final DomainPersistenceProperties domainPersistenceProperties;

    @Override
    public Future<List<Statement>> resolve(List<Statement> statements, ApplicationKey applicationKey, String projectId) {
        // one lookup per distinct name, shared by every statement that names the entity
        Map<String, Future<EntityDescriptor>> lookups = new LinkedHashMap<>();
        for (Statement statement : statements) {
            for (String name : names(statement)) {
                lookups.computeIfAbsent(name, key -> requireEntity(name, applicationKey, projectId));
            }
        }
        return Future.all(new ArrayList<>(lookups.values()))
                     .map(v -> {
                         Function<String, EntityDescriptor> entity = name -> lookups.get(name).result();
                         return statements.stream()
                                          .map(statement -> statement instanceof InsertStatement insert
                                                  ? identifyFromRow(insert, writable(entity.apply(insert.tableName())))
                                                  : address(statement, entity))
                                          .toList();
                     });
    }

    @Override
    public List<Statement> resolve(List<Statement> statements, EntityDescriptor entity) {
        Function<String, EntityDescriptor> own = name -> {
            Validate.isTrue(entity.name().equals(name), "A named query of %s acts on %s, not %s",
                            entity.name(), entity.name(), name);
            return entity;
        };
        return statements.stream().map(statement -> address(statement, own)).toList();
    }

    @Override
    public Statement confine(Statement statement, EntityDescriptor entity, String tenantId, Map<String, Object> parameters) {
        return switch (statement) {
            case InsertStatement insert -> {
                InsertStatement row = tenantId != null ? withTenant(insert, entity, tenantId, parameters) : insert;
                yield identify(row, entity, tenantId, rowValue(row, entity, entity.idFieldName(), parameters));
            }
            case UpdateStatement update -> {
                if (tenantId != null) {
                    Validate.isTrue(!update.assignments().containsKey(tenantField(entity)),
                                    "UPDATE %s cannot assign %s", entity.name(), tenantField(entity));
                }
                yield new UpdateStatement(update.tableName(), update.assignments(),
                                          confine(update.whereClause(), entity, tenantId), update.refresh());
            }
            case DeleteStatement delete -> new DeleteStatement(delete.tableName(), confine(delete.whereClause(), entity, tenantId),
                                                               delete.refresh());
            default -> throw new IllegalArgumentException(kind(statement) + " is not a write");
        };
    }

    private Future<EntityDescriptor> requireEntity(String name, ApplicationKey applicationKey, String projectId) {
        String organizationId = applicationKey.organizationId();
        // an entity's name is unique within its application, so the application's entity of that name is found and
        // answers only when it is the project's; an entity of another project fails as an unknown name does
        return entityDefinitionRepository.findById(DomainUtil.createEntityDefinitionId(applicationKey, name), organizationId)
                                         .map(definition -> {
                                             Validate.isTrue(definition != null && definition.isPublished()
                                                                     && projectId.equals(definition.getProjectId()),
                                                             "Project %s has no published entity named %s", projectId, name);
                                             // the definition id ignores case, so a name in the wrong case finds the
                                             // entity it was meant for, which the error can then suggest
                                             EntityDescriptor ret = definition.toDescriptor();
                                             Validate.isTrue(ret.name().equals(name),
                                                             "Project %s has no published entity named %s; did you mean %s?",
                                                             projectId, name, ret.name());
                                             return ret;
                                         });
    }

    /**
     * The entity names a statement carries.
     */
    private static List<String> names(Statement statement) {
        return switch (statement) {
            case InsertStatement insert -> List.of(insert.tableName());
            case UpdateStatement update -> List.of(update.tableName());
            case DeleteStatement delete -> List.of(delete.tableName());
            case SelectStatement select -> List.of(select.tableName());
            case AggregateStatement aggregate -> List.of(aggregate.tableName());
            case ReindexStatement reindex -> List.of(reindex.source(), reindex.dest());
            default -> throw new IllegalArgumentException(kind(statement) + " does not act on an entity");
        };
    }

    /**
     * Replaces the entity names a statement carries with the entities' indices.
     */
    private static Statement address(Statement statement, Function<String, EntityDescriptor> entity) {
        return switch (statement) {
            case InsertStatement insert -> new InsertStatement(writable(entity.apply(insert.tableName())).itemIndex(), insert.columns(),
                                                               insert.values(), insert.refresh(), insert.routing(), insert.documentId());
            case UpdateStatement update -> new UpdateStatement(writable(entity.apply(update.tableName())).itemIndex(), update.assignments(),
                                                               update.whereClause(), update.refresh());
            case DeleteStatement delete -> new DeleteStatement(writable(entity.apply(delete.tableName())).itemIndex(), delete.whereClause(),
                                                               delete.refresh());
            case SelectStatement select -> new SelectStatement(entity.apply(select.tableName()).itemIndex(), select.columns(),
                                                               select.whereClause(), select.orderBy(), select.limit());
            case AggregateStatement aggregate -> new AggregateStatement(entity.apply(aggregate.tableName()).itemIndex(),
                                                                        aggregate.projections(), aggregate.whereClause(),
                                                                        aggregate.groupBy(), aggregate.orderBy(), aggregate.limit());
            case ReindexStatement reindex -> {
                requireRowScopedScript(reindex);
                yield new ReindexStatement(writable(entity.apply(reindex.source())).itemIndex(),
                                           writable(entity.apply(reindex.dest())).itemIndex(),
                                           reindex.conflicts(), reindex.maxDocs(), reindex.slices(),
                                           reindex.size(), reindex.sourceFields(), reindex.query(),
                                           reindex.script(), reindex.waitForReindex(), reindex.skipIfNoSource());
            }
            default -> throw new IllegalArgumentException(kind(statement) + " does not act on an entity");
        };
    }

    // A statement changes documents where they are stored, so it would store a secret it is given as it is, and leave
    // the secrets of the documents it changes or deletes in the secret storage
    private static EntityDescriptor writable(EntityDescriptor entity) {
        Validate.isTrue(!entity.isHoldingSecrets(),
                        "%s holds secrets, so it cannot be used in an INSERT, UPDATE, DELETE or REINDEX; write it through its repository", entity.name());
        return entity;
    }

    /**
     * A migration's rows are literal, so an INSERT takes its identity from the row when it is resolved.
     */
    private InsertStatement identifyFromRow(InsertStatement insert, EntityDescriptor entity) {
        String tenantId = entity.multiTenancyType() == MultiTenancyType.SHARED
                ? rowValue(insert, entity, tenantField(entity), Map.of()) : null;
        return identify(insert, entity, tenantId, rowValue(insert, entity, entity.idFieldName(), Map.of()));
    }

    /**
     * Addresses an INSERT at the entity's index with the document id and routing the entity service gives a row it
     * saves, so the row is reachable through the entity's repository afterwards.
     *
     * @param tenantId the row's tenant, or null for an entity that is not SHARED
     * @param id       the row's id
     */
    private static InsertStatement identify(InsertStatement insert, EntityDescriptor entity, String tenantId, String id) {
        Validate.isTrue(insert.routing() == null && insert.documentId() == null,
                        "INSERT INTO %s: ROUTING and DOCUMENT_ID are derived from the row's fields", entity.name());
        return new InsertStatement(entity.itemIndex(), insert.columns(), insert.values(), insert.refresh(), tenantId,
                                   DomainUtil.createEntityDocumentId(entity.multiTenancyType(), tenantId, id));
    }

    /**
     * Returns the row with its tenant field holding the tenant; a row that names another tenant is refused.
     */
    private InsertStatement withTenant(InsertStatement insert, EntityDescriptor entity, String tenantId, Map<String, Object> parameters) {
        String tenantField = tenantField(entity);
        InsertStatement ret;
        if (insert.columns().contains(tenantField)) {
            String named = rowValue(insert, entity, tenantField, parameters);
            Validate.isTrue(named.equals(tenantId), "INSERT INTO %s names tenant %s, but the participant belongs to %s",
                            entity.name(), named, tenantId);
            ret = insert;
        } else {
            List<String> columns = new ArrayList<>(insert.columns());
            columns.add(tenantField);
            List<Object> values = new ArrayList<>(insert.values());
            values.add(tenantId);
            ret = new InsertStatement(insert.tableName(), columns, values, insert.refresh(), insert.routing(), insert.documentId());
        }
        return ret;
    }

    /**
     * The value an INSERT gives a column, bound against the parameters, which the row has to carry as a non-blank string.
     */
    private static String rowValue(InsertStatement insert, EntityDescriptor entity, String column, Map<String, Object> parameters) {
        Validate.isTrue(insert.columns().size() == insert.values().size(),
                        "INSERT INTO %s lists %d columns and %d values", entity.name(), insert.columns().size(), insert.values().size());
        int position = insert.columns().indexOf(column);
        Validate.isTrue(position >= 0, "INSERT INTO %s must list the %s column", entity.name(), column);
        Object value = ParameterUtils.bind(insert.values().get(position), parameters);
        Validate.isTrue(value instanceof String text && !text.isBlank(),
                        "INSERT INTO %s: %s must be a non-blank string", entity.name(), column);
        return (String) value;
    }

    /**
     * Narrows a WHERE clause to the tenant's documents.
     *
     * @param tenantId the tenant, or null for an entity that is not SHARED, whose clause is returned as is
     */
    private WhereClause confine(WhereClause whereClause, EntityDescriptor entity, String tenantId) {
        WhereClause ret;
        if (tenantId == null) {
            ret = whereClause;
        } else {
            // quoted as the grammar writes a string literal, which is how QueryBuilder tells it from a number
            ret = new WhereClause.AndClause(whereClause, new WhereClause.Condition(tenantField(entity), "=", "'" + tenantId + "'"));
        }
        return ret;
    }

    /**
     * The field holding an item's tenant on a SHARED entity: the entity's own tenant id field, or else the platform's.
     */
    private String tenantField(EntityDescriptor entity) {
        Validate.isTrue(entity.multiTenancyType() == MultiTenancyType.SHARED, "Entity %s has no tenant field", entity.name());
        return entity.tenantFieldName(domainPersistenceProperties.getTenantIdFieldName());
    }

    /**
     * Refuses a REINDEX whose SCRIPT reaches a row's index, id or routing, naming the access and where it is.
     */
    private static void requireRowScopedScript(ReindexStatement reindex) {
        String script = reindex.script();
        Matcher access = script != null ? SCRIPT_METADATA_ACCESS.matcher(script) : null;
        if (access != null && access.find()) {
            Matcher shown = SCRIPT_ACCESS_SHOWN.matcher(script).region(access.start(), script.length());
            throw new IllegalArgumentException(String.format(
                    "REINDEX %s INTO %s: the SCRIPT uses %s at character %d. A reindex script changes the row through "
                            + "ctx._source and can skip or delete it by setting ctx.op to 'noop' or 'delete'. The row's index, "
                            + "id and routing belong to the platform, so the script cannot use ctx in any other way or call "
                            + "metadata().",
                    reindex.source(), reindex.dest(), shown.lookingAt() ? shown.group() : access.group(), access.start() + 1));
        }
    }

    private static String kind(Statement statement) {
        return statement.getClass().getSimpleName().replace("Statement", "");
    }
}
