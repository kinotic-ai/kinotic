package org.kinotic.persistence.internal.api.services;

import co.elastic.clients.elasticsearch.ElasticsearchAsyncClient;
import com.github.benmanes.caffeine.cache.AsyncLoadingCache;
import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.domain.api.config.DomainPersistenceProperties;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.kinotic.domain.internal.api.services.EntitySecretService;
import org.kinotic.domain.api.model.persistence.idl.decorators.SecretDecorator;
import org.kinotic.idl.api.schema.decorators.C3Decorator;
import org.kinotic.persistence.api.config.PersistenceProperties;
import org.kinotic.domain.api.model.persistence.EntityDefinition;
import org.kinotic.domain.api.model.persistence.EntityDescriptor;
import org.kinotic.persistence.api.services.NamedQueriesService;
import org.kinotic.persistence.api.services.security.AuthorizationServiceFactory;
import org.kinotic.persistence.internal.api.services.json.hooks.impl.TokenBufferUpsertPreProcessor;
import org.kinotic.core.api.utils.KinoticUtil;
import org.kinotic.persistence.internal.api.services.json.hooks.ReadPostProcessor;
import org.kinotic.persistence.internal.api.services.json.hooks.ReadPreProcessor;
import org.kinotic.persistence.internal.api.services.json.hooks.UpsertFieldTransformer;
import org.kinotic.domain.api.model.persistence.DecoratedProperty;
import org.kinotic.domain.api.repositories.EntityDefinitionRepository;
import org.kinotic.persistence.internal.cache.DefaultCaffeineCacheFactory;
import org.kinotic.persistence.internal.utils.PersistenceUtil;
import org.springframework.stereotype.Component;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Owns the cache of {@link EntityService}s, keyed by {@code (organizationId, entityDefinitionId)},
 * and builds one on a miss. Building an EntityService needs a lot of dependencies, which is why
 * this is its own component.
 * Created by Navíd Mitchell 🤪 on 5/10/23.
 */
@Component
public class EntityServiceCache {

    private final AuthorizationServiceFactory authServiceFactory;
    private final CrudServiceTemplate crudServiceTemplate;
    private final ElasticsearchAsyncClient esAsyncClient;
    private final NamedQueriesService namedQueriesService;
    private final JsonMapper jsonMapper;
    private final JsonMapper upsertJsonMapper;
    private final EntityVersionWriter unversionedVersionWriter;
    private final ReadPreProcessor readPreProcessor;
    private final ReadPostProcessor readPostProcessor;
    private final EntityDefinitionRepository entityDefinitionRepository;
    private final DomainPersistenceProperties domainPersistenceProperties;
    private final EntitySecretService entitySecretService;
    private final Map<String, UpsertFieldTransformer> upsertFieldTransformers;
    private final AsyncLoadingCache<CacheKey, EntityService> cache;

    public EntityServiceCache(AuthorizationServiceFactory authServiceFactory,
                                    CrudServiceTemplate crudServiceTemplate,
                                    ElasticsearchAsyncClient esAsyncClient,
                                    NamedQueriesService namedQueriesService,
                                    JsonMapper jsonMapper,
                                    ReadPreProcessor readPreProcessor,
                                    ReadPostProcessor readPostProcessor,
                                    EntityDefinitionRepository entityDefinitionRepository,
                                    PersistenceProperties persistenceProperties,
                                    DomainPersistenceProperties domainPersistenceProperties,
                                    List<UpsertFieldTransformer> upsertFieldTransformers,
                                    EntitySecretService entitySecretService,
                                    DefaultCaffeineCacheFactory cacheFactory) {
        this.authServiceFactory = authServiceFactory;
        this.crudServiceTemplate = crudServiceTemplate;
        this.esAsyncClient = esAsyncClient;
        this.namedQueriesService = namedQueriesService;
        this.jsonMapper = jsonMapper;
        // Jackson 3 fails on trailing tokens by default; an upsert transformer reads one field's value and leaves
        // the parser on the rest of the input, so the check is off in this mapper. A mapper holds its own
        // deserializer caches, so the one copy is shared by every entity service
        this.upsertJsonMapper = jsonMapper.rebuild()
                                          .disable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                                          .build();
        this.readPreProcessor = readPreProcessor;
        this.readPostProcessor = readPostProcessor;
        this.entityDefinitionRepository = entityDefinitionRepository;
        this.domainPersistenceProperties = domainPersistenceProperties;
        this.entitySecretService = entitySecretService;

        this.unversionedVersionWriter = new EntityVersionWriter(jsonMapper, null);

        this.upsertFieldTransformers = PersistenceUtil.listToMap(upsertFieldTransformers,
                                                                t -> t.implementsDecorator().getName());

        this.cache = cacheFactory.<CacheKey, EntityService>newBuilder()
                                 .name("entityServiceCache")
                                 .expireAfterAccess(Duration.ofHours(20))
                                 .maximumSize(persistenceProperties.getEntityServiceCacheMaxSize())
                                 .buildAsync(this::load);
    }

    /**
     * Returns the {@link EntityService} for {@code entityDefinitionId} within {@code organizationId},
     * building and caching it on a miss.
     */
    public Future<EntityService> get(String organizationId, String entityDefinitionId) {
        return KinoticUtil.toFuture(cache.get(new CacheKey(organizationId, entityDefinitionId)));
    }

    /**
     * Evicts the cached {@link EntityService} for {@code entityDefinitionId} within {@code organizationId}.
     */
    public void evict(String organizationId, String entityDefinitionId) {
        cache.asMap().remove(new CacheKey(organizationId, entityDefinitionId));
    }

    // Caffeine's AsyncCacheLoader contract requires the (key, executor) signature and a CompletableFuture result
    private CompletableFuture<EntityService> load(CacheKey key, Executor executor) {
        return entityDefinitionRepository.findById(key.entityDefinitionId(), key.organizationId())
                .map(entityDefinition -> {
                    Validate.notNull(entityDefinition, "No EntityDefinition found for %s", key);
                    return entityDefinition;
                })
                .compose(this::createEntityService)
                .toCompletionStage()
                .toCompletableFuture();
    }

    public Future<EntityService> createEntityService(EntityDefinition entityDefinition) {

        if(entityDefinition == null){
            return Future.failedFuture(new IllegalArgumentException("EntityDefinition must not be null"));
        } else if (!entityDefinition.isPublished()) {
            return Future.failedFuture(new IllegalArgumentException("EntityDefinition must be published"));
        }

        // Map of jsonPath to the transformer of its decorator
        Map<String, UpsertFieldTransformer> fieldTransformers = new LinkedHashMap<>();

        for(DecoratedProperty decoratedProperty : entityDefinition.getDecoratedProperties()){

            for(C3Decorator decorator : decoratedProperty.getDecorators()){

                UpsertFieldTransformer transformer = upsertFieldTransformers.get(decorator.getClass().getName());
                if(transformer != null){
                    fieldTransformers.put(decoratedProperty.getJsonPath(), transformer);
                }
            }
        }

        EntityDescriptor entityDescriptor = entityDefinition.toDescriptor();

        // by the descriptor's paths, which name every field that uses a type; the decorated properties name the first
        for(String secretPath : entityDescriptor.secretPaths()){
            fieldTransformers.put(secretPath, upsertFieldTransformers.get(SecretDecorator.class.getName()));
        }

        // an entity without a version field has no version to write, so every such entity shares one writer
        String versionFieldName = entityDescriptor.versionFieldName();
        EntityVersionWriter versionWriter = versionFieldName != null ? new EntityVersionWriter(jsonMapper, versionFieldName)
                                                                     : unversionedVersionWriter;

        return authServiceFactory.createEntityDefinitionAuthorizationService(entityDefinition)
                                 .map(authService -> new DefaultEntityService(
                                         authService,
                                         crudServiceTemplate,
                                         new TokenBufferUpsertPreProcessor(domainPersistenceProperties,
                                                                           upsertJsonMapper,
                                                                           entityDescriptor,
                                                                           fieldTransformers),
                                         esAsyncClient,
                                         namedQueriesService,
                                         jsonMapper,
                                         readPreProcessor,
                                         readPostProcessor,
                                         versionWriter,
                                         entitySecretService,
                                         entityDescriptor));
    }

    private record CacheKey(String organizationId, String entityDefinitionId) {}

}
