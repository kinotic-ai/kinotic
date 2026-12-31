package org.kinotic.management.api.services;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.kinotic.idl.api.directory.ServiceDeclaration;
import org.kinotic.idl.api.directory.ResolvableTypeConverter;
import org.kinotic.management.api.services.deployment.MicroserviceDeploymentService;
import org.kinotic.management.api.services.deployment.UiDeploymentService;
import org.kinotic.management.api.services.AlertService;
import org.kinotic.management.internal.api.services.DefaultApplicationService;
import org.kinotic.management.internal.api.services.DefaultProjectService;
import org.kinotic.management.internal.api.services.deployment.DefaultMicroserviceDeploymentService;
import org.kinotic.management.internal.api.services.deployment.DefaultUiDeploymentService;
import org.kinotic.management.internal.api.services.DefaultAlertService;
import org.kinotic.idl.api.converter.jsonschema.McpJsonSchemaGenerator;
import org.kinotic.idl.api.schema.ComplexC3Type;
import org.kinotic.idl.api.schema.FunctionDefinition;
import org.kinotic.idl.api.schema.NamespaceDefinition;
import org.kinotic.idl.api.schema.ObjectC3Type;
import org.kinotic.idl.api.schema.ParameterDefinition;
import org.kinotic.idl.api.schema.ServiceDefinition;
import org.kinotic.idl.api.schema.decorators.McpToolC3Decorator;
import org.kinotic.idl.api.schema.decorators.NotNullC3Decorator;
import org.kinotic.idl.internal.api.converter.DefaultIdlConverterFactory;
import org.kinotic.idl.internal.directory.C3SchemaToC3Type;
import org.kinotic.idl.internal.directory.DefaultResolvableTypeConverter;
import org.kinotic.core.api.annotations.Publish;
import org.kinotic.core.api.security.Participant;
import org.kinotic.idl.internal.directory.DefaultSchemaService;
import org.kinotic.idl.internal.directory.JsonNodeToC3Type;
import org.kinotic.idl.internal.directory.ReactiveToC3Type;
import org.kinotic.idl.internal.directory.TokenBufferToC3Type;
import org.kinotic.idl.internal.directory.jdk.ArrayToC3Type;
import org.kinotic.idl.internal.directory.jdk.BooleanToC3Type;
import org.kinotic.idl.internal.directory.jdk.ByteToC3Type;
import org.kinotic.idl.internal.directory.jdk.CharacterToC3Type;
import org.kinotic.idl.internal.directory.jdk.DateToC3Type;
import org.kinotic.idl.internal.directory.jdk.DoubleToC3Type;
import org.kinotic.idl.internal.directory.jdk.EnumToC3Type;
import org.kinotic.idl.internal.directory.jdk.FloatToC3Type;
import org.kinotic.idl.internal.directory.jdk.IntegerToC3Type;
import org.kinotic.idl.internal.directory.jdk.IterableToC3Type;
import org.kinotic.idl.internal.directory.jdk.LongToC3Type;
import org.kinotic.idl.internal.directory.jdk.MapToC3Type;
import org.kinotic.idl.internal.directory.jdk.ObjectToC3Type;
import org.kinotic.idl.internal.directory.jdk.OptionalToC3Type;
import org.kinotic.idl.internal.directory.jdk.ShortToC3Type;
import org.kinotic.idl.internal.directory.jdk.StringToC3Type;
import org.kinotic.idl.internal.directory.jdk.URIToC3Type;
import org.kinotic.idl.internal.directory.jdk.VoidToC3Type;
import io.vertx.core.Future;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.AnnotatedBeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.ReactiveAdapterRegistry;
import org.springframework.core.ReactiveTypeDescriptor;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.util.ClassUtils;
import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;

/**
 * Verifies every MCP-exposed management-api service converts to a ServiceDefinition with the same converter set
 * the server wires at startup — an unconvertible type anywhere in a signature rejects the service's
 * registration in the directory, and with it the server's startup.
 */
public class McpServiceSchemaTest {

    @Test
    public void mcpExposedServicesConvert() {
        NamespaceDefinition namespaceDefinition =
                schemaFactory().createForServices(List.of(new ServiceDeclaration(ProjectService.class, DefaultProjectService.class),
                                                           new ServiceDeclaration(ApplicationService.class, DefaultApplicationService.class),
                                                           new ServiceDeclaration(MicroserviceDeploymentService.class, DefaultMicroserviceDeploymentService.class),
                                                           new ServiceDeclaration(UiDeploymentService.class, DefaultUiDeploymentService.class),
                                                           new ServiceDeclaration(AlertService.class, DefaultAlertService.class)));

        Assertions.assertEquals(5, namespaceDefinition.getServices().size());
    }

    @Test
    public void inheritedJavadocDescriptionsResolveAcrossModules() {
        NamespaceDefinition namespaceDefinition =
                schemaFactory().createForServices(List.of(new ServiceDeclaration(TestCrudSweptService.class, TestCrudSweptService.class)));

        ServiceDefinition service = namespaceDefinition.getServices()
                                                       .stream()
                                                       .findFirst()
                                                       .orElseThrow();
        FunctionDefinition findById = service.getFunctions()
                                             .stream()
                                             .filter(function -> function.getName().equals("findById"))
                                             .findFirst()
                                             .orElseThrow();

        // the description is CrudService.findById's Javadoc, read from the kinotic-core jar resource the
        // McpToolDocProcessor emitted when kinotic-core compiled — guarding the conventions wiring and the
        // cross-module ancestor walk together
        McpToolC3Decorator decorator = findById.findDecorator(McpToolC3Decorator.class);
        Assertions.assertNotNull(decorator);
        Assertions.assertEquals("Retrieves an entity by its id.", decorator.getDescription());
    }

    @Test
    public void inheritedCrudHintsResolveAcrossModules() {
        NamespaceDefinition namespaceDefinition =
                schemaFactory().createForServices(List.of(new ServiceDeclaration(ProjectService.class, DefaultProjectService.class)));

        ServiceDefinition service = namespaceDefinition.getServices()
                                                       .stream()
                                                       .findFirst()
                                                       .orElseThrow();

        // ProjectService's bare @McpTool states no hints, so syncIndex serves the one @McpToolInfo states
        // on CrudService in kinotic-core — a function ProjectService only inherits, and one whose name
        // matches no rule, so nothing but the annotation can be the source
        McpToolC3Decorator syncIndex = mcpTool(service, "syncIndex");
        Assertions.assertTrue(syncIndex.isIdempotentHint());
        Assertions.assertFalse(syncIndex.isReadOnlyHint());
        Assertions.assertFalse(syncIndex.isDestructiveHint());

        McpToolC3Decorator deleteById = mcpTool(service, "deleteById");
        Assertions.assertTrue(deleteById.isDestructiveHint());
        Assertions.assertTrue(deleteById.isIdempotentHint());
        Assertions.assertFalse(deleteById.isReadOnlyHint());

        // nothing states hints for a function ProjectService declares itself, so its name decides
        McpToolC3Decorator createIfNotExist = mcpTool(service, "createProjectIfNotExist");
        Assertions.assertTrue(createIfNotExist.isIdempotentHint());
        Assertions.assertFalse(createIfNotExist.isDestructiveHint());
        Assertions.assertEquals("Project Service Create Project If Not Exist", createIfNotExist.getTitle());
    }

    @Test
    public void deletingAnApplicationOrAProjectSaysWhatGoesWithIt() {
        NamespaceDefinition namespaceDefinition =
                schemaFactory().createForServices(List.of(new ServiceDeclaration(ApplicationService.class, DefaultApplicationService.class),
                                                           new ServiceDeclaration(ProjectService.class, DefaultProjectService.class)));

        // CrudService describes its delete as deleting one entity, which would hide from a caller that these two
        // delete projects, users and entity data with it; each service's own declaration says so, and states the
        // hints CrudService's would have
        for (ServiceDefinition service : namespaceDefinition.getServices()) {
            for (String delete : List.of("deleteById", "deleteByIdSync")) {
                McpToolC3Decorator tool = mcpTool(service, delete);
                Assertions.assertTrue(tool.getDescription().contains("everything kept for it"), service.getName() + "." + delete);
                Assertions.assertTrue(tool.getDescription().contains("entity definitions"), service.getName() + "." + delete);
                Assertions.assertTrue(tool.isDestructiveHint(), service.getName() + "." + delete);
                Assertions.assertTrue(tool.isIdempotentHint(), service.getName() + "." + delete);
                Assertions.assertFalse(tool.isReadOnlyHint(), service.getName() + "." + delete);
                Assertions.assertFalse(tool.isOpenWorldHint(), service.getName() + "." + delete);
            }
        }
    }

    @Test
    public void openWorldHintSeparatesFunctionsThatCallOut() {
        NamespaceDefinition namespaceDefinition =
                schemaFactory().createForServices(List.of(new ServiceDeclaration(ProjectService.class, DefaultProjectService.class)));

        ServiceDefinition service = namespaceDefinition.getServices()
                                                       .stream()
                                                       .findFirst()
                                                       .orElseThrow();

        // MCP defaults openWorldHint to true, so every function that only touches the platform's own data
        // has to say false for a host to read it as the closed-domain call it is
        Assertions.assertFalse(mcpTool(service, "findByRepoFullName").isOpenWorldHint());
        Assertions.assertFalse(mcpTool(service, "createProjectIfNotExist").isOpenWorldHint());
        Assertions.assertFalse(mcpTool(service, "deleteById").isOpenWorldHint());

        // retryRepoInitialization delegates to the repo provisioner, which reaches GitHub
        McpToolC3Decorator retry = mcpTool(service, "retryRepoInitialization");
        Assertions.assertTrue(retry.isOpenWorldHint());
        // the @McpTool that states the open world states the rest of the hints too, matching what the
        // function name implied on its own
        Assertions.assertFalse(retry.isReadOnlyHint());
        Assertions.assertFalse(retry.isDestructiveHint());
        Assertions.assertFalse(retry.isIdempotentHint());

        // findPackageVersions asks npm for the packages Kinotic does not publish
        McpToolC3Decorator packageVersions = mcpTool(service, "findPackageVersions");
        Assertions.assertTrue(packageVersions.isOpenWorldHint());
        Assertions.assertTrue(packageVersions.isReadOnlyHint());
    }

    @Test
    public void everyAlertFunctionIsATool() {
        NamespaceDefinition namespaceDefinition =
                schemaFactory().createForServices(List.of(new ServiceDeclaration(AlertService.class, DefaultAlertService.class)));

        ServiceDefinition service = namespaceDefinition.getServices()
                                                       .stream()
                                                       .findFirst()
                                                       .orElseThrow();

        // the ones that read are hinted by their names
        for (String reader : List.of("findVulnerabilitiesMostSevereFirst", "findAll", "findAllForApplication", "findAllForProject",
                                     "countUnacknowledged", "countUnacknowledgedForApplication", "countUnacknowledgedForProject")) {
            Assertions.assertTrue(mcpTool(service, reader).isReadOnlyHint(), reader);
        }

        // acknowledge changes an alert, and its own @McpTool states what its name leaves out
        McpToolC3Decorator acknowledge = mcpTool(service, "acknowledge");
        Assertions.assertFalse(acknowledge.isReadOnlyHint());
        Assertions.assertFalse(acknowledge.isDestructiveHint());
        Assertions.assertTrue(acknowledge.isIdempotentHint());
    }

    @Test
    public void everyToolSaysWhatEachArgumentIsAndWhichMayBeLeftOut() {
        NamespaceDefinition namespaceDefinition = schemaFactory().createForServices(publishedServices());

        McpJsonSchemaGenerator schemaGenerator = new McpJsonSchemaGenerator(new DefaultIdlConverterFactory());
        Map<String, ObjectC3Type> models = new HashMap<>();
        for (ComplexC3Type type : namespaceDefinition.getComplexC3Types()) {
            if (type instanceof ObjectC3Type model) {
                models.put(model.getQualifiedName(), model);
            }
        }

        Set<String> undescribed = new TreeSet<>();
        Set<String> untyped = new TreeSet<>();
        Set<String> optional = new TreeSet<>();
        for (ServiceDefinition service : namespaceDefinition.getServices()) {
            for (FunctionDefinition function : service.getFunctions()) {
                if (function.containsDecorator(McpToolC3Decorator.class)) {
                    JsonNode arguments = schemaGenerator.generateInputSchema(function, models).path("properties");
                    for (ParameterDefinition parameter : function.getParameters()) {
                        String argument = service.getName() + "." + function.getName() + "." + parameter.getName();
                        if (parameter.getMetadata() == null) {
                            undescribed.add(argument);
                        }
                        if (!arguments.path(parameter.getName()).has("type")) {
                            untyped.add(argument);
                        }
                        if (!parameter.containsDecorator(NotNullC3Decorator.class)) {
                            optional.add(argument);
                        }
                    }
                }
            }
        }

        // a model calls a tool from its schema alone, so an argument without a description is one it guesses at
        Assertions.assertEquals(Set.of(), undescribed);
        // connector directories refuse a tool with an argument that states no type beside its reference
        Assertions.assertEquals(Set.of(), untyped);
        Assertions.assertEquals(Set.of("LogService.findWorkloadLog.before",
                                       "OrganizationFeatureFlagService.findAllEnabled.applicationId",
                                       "OrganizationFeatureFlagService.findAllEnabled.tenantId",
                                       "OrganizationFeatureFlagService.isEnabled.applicationId",
                                       "OrganizationFeatureFlagService.isEnabled.tenantId",
                                       "OwnedOidcConfigurationService.copy.applicationId",
                                       "OwnedOidcConfigurationService.save.clientSecret"),
                                optional);
    }

    private static List<ServiceDeclaration> publishedServices() {
        // interfaces are not candidates of the provider by default, since it looks for components
        ClassPathScanningCandidateComponentProvider provider = new ClassPathScanningCandidateComponentProvider(false) {
            @Override
            protected boolean isCandidateComponent(AnnotatedBeanDefinition beanDefinition) {
                return beanDefinition.getMetadata().isInterface();
            }
        };
        provider.addIncludeFilter(new AnnotationTypeFilter(Publish.class, false, true));
        return provider.findCandidateComponents(ProjectService.class.getPackageName())
                       .stream()
                       .map(candidate -> ClassUtils.resolveClassName(candidate.getBeanClassName(), null))
                       .map(service -> new ServiceDeclaration(service, service))
                       .toList();
    }

    private static McpToolC3Decorator mcpTool(ServiceDefinition service, String functionName) {
        McpToolC3Decorator ret = service.getFunctions()
                                        .stream()
                                        .filter(function -> function.getName().equals(functionName))
                                        .findFirst()
                                        .orElseThrow()
                                        .findDecorator(McpToolC3Decorator.class);
        Assertions.assertNotNull(ret, functionName + " is not exposed as a tool");
        return ret;
    }

    private static DefaultSchemaService schemaFactory() {
        List<ResolvableTypeConverter> converters = List.of(new ArrayToC3Type(),
                                                           new BooleanToC3Type(),
                                                           new ByteToC3Type(),
                                                           new CharacterToC3Type(),
                                                           new DateToC3Type(),
                                                           new DoubleToC3Type(),
                                                           new EnumToC3Type(),
                                                           new FloatToC3Type(),
                                                           new IntegerToC3Type(),
                                                           new IterableToC3Type(),
                                                           new LongToC3Type(),
                                                           new MapToC3Type(),
                                                           new ObjectToC3Type(),
                                                           new OptionalToC3Type(),
                                                           new ShortToC3Type(),
                                                           new StringToC3Type(),
                                                           new URIToC3Type(),
                                                           new VoidToC3Type(),
                                                           new TokenBufferToC3Type(),
                                                           new JsonNodeToC3Type(),
                                                           new C3SchemaToC3Type(),
                                                           new ReactiveToC3Type(registryProvider()));
        return new DefaultSchemaService(new DefaultResolvableTypeConverter(converters), Set.of(Participant.class));
    }

    // a registry carrying the Vert.x Future adapter DefaultKinotic registers at startup, so the
    // converter set here matches what the server wires — the shared registry alone cannot convert
    // the Future returns the CRUD interfaces declare
    private static ObjectProvider<ReactiveAdapterRegistry> registryProvider() {
        ReactiveAdapterRegistry registry = new ReactiveAdapterRegistry();
        registry.registerReactiveType(ReactiveTypeDescriptor.singleOptionalValue(Future.class,
                                                                                 (Supplier<Future<?>>) Future::succeededFuture),
                                      source -> Mono.fromCompletionStage(((Future<?>) source).toCompletionStage()),
                                      publisher -> Future.fromCompletionStage(Mono.from(publisher).toFuture()));
        return new ObjectProvider<>() {
            @Override
            public ReactiveAdapterRegistry getIfAvailable() {
                return registry;
            }
        };
    }

}
