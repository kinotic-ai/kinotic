package org.kinotic.app.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.Validate;
import org.kinotic.app.api.services.ApplicationServiceDirectory;
import org.kinotic.app.internal.api.ee.services.UseToolCatalog;
import org.kinotic.core.api.directory.ServiceDirectory;
import org.kinotic.core.api.directory.ServiceDirectoryEntry;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.model.ApplicationKey;
import org.kinotic.core.api.utils.ZoneUtil;
import org.kinotic.domain.api.repositories.ApplicationRepository;
import org.kinotic.domain.api.repositories.ServiceDirectoryEntryRepository;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.idl.api.schema.ServiceDefinition;
import org.kinotic.idl.api.schema.decorators.AuthzCheckC3Decorator;
import org.kinotic.idl.api.schema.decorators.AuthzResourceC3Decorator;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultApplicationServiceDirectory implements ApplicationServiceDirectory {

    private static final Pattern IDENTIFIER = Pattern.compile("^[A-Za-z_$][A-Za-z0-9_$]*$");
    private static final Pattern NAMESPACE = Pattern.compile("^[A-Za-z_$][A-Za-z0-9_$]*(\\.[A-Za-z_$][A-Za-z0-9_$]*)*$");

    private final SecurityContext securityContext;
    private final ApplicationRepository applications;
    private final ObjectProvider<ServiceDirectory> directoryProvider;
    private final UseToolCatalog useToolCatalog;
    private final ServiceDirectoryEntryRepository entries;

    @Override
    public Future<Void> register(ServiceDirectoryEntry entry) {
        Validate.notNull(entry, "entry cannot be null");
        Validate.notBlank(entry.getApplicationId(), "The entry names no application");
        Validate.notNull(entry.getServiceDefinition(), "The entry carries no service definition");
        // the namespace and name become the service's CRI and appear in this server's log, so both are held to
        // identifiers; a service may publish without a namespace
        String name = entry.getServiceDefinition().getName();
        String namespace = entry.getServiceDefinition().getNamespace();
        Validate.isTrue(name != null && IDENTIFIER.matcher(name).matches(), "The service name is not an identifier");
        Validate.isTrue(namespace == null || namespace.isEmpty() || NAMESPACE.matcher(namespace).matches(),
                        "The service namespace is not a dotted identifier");
        String applicationId = entry.getApplicationId();
        String organizationId = securityContext.requireParticipant(OrganizationParticipant.class).getOrganizationId();
        String zone = DomainUtil.applicationZone(organizationId, applicationId);
        // a service of the application is addressed in the application's zone, or in one of its own labels under it
        Validate.isTrue(zone.equals(entry.getZone()) || (entry.getZone() != null && entry.getZone().startsWith(zone + ".")),
                        "The service %s is declared in the zone '%s', which is not the application's",
                        entry.getServiceDefinition().getQualifiedName(), entry.getZone());
        ServiceDirectory directory = directoryProvider.getIfAvailable();
        Validate.validState(directory != null, "This server holds no service directory to register a service in");
        // the organization is the caller's, whatever the entry names
        entry.setOrganizationId(organizationId);
        // read before the directory names the zone as the namespace of a service published in none
        String entryId = ZoneUtil.serviceId(entry.getZone(), namespace, name);
        return applications.requireById(applicationId, organizationId)
                           .compose(application -> keptAsDeployed(entry.getServiceDefinition(), entryId))
                           .compose(kept -> kept
                                   ? Future.<Void>succeededFuture()
                                   : directory.register(entry)
                                              .onSuccess(v -> useToolCatalog.invalidate(new ApplicationKey(organizationId, applicationId)))
                                              .onSuccess(v -> log.info("Registered the service {} of application {} in the directory",
                                                                       entry.getServiceDefinition().getQualifiedName(), applicationId)));
    }

    // The runtime of a service deployed before services declared their authorization registers the definition it
    // was deployed with each time it connects, and a registration refused fails its connection. The directory
    // keeps the contract it holds for such a service, served unchecked, until one that declares is registered
    private Future<Boolean> keptAsDeployed(ServiceDefinition definition, String entryId) {
        boolean declares = definition.containsDecorator(AuthzResourceC3Decorator.class)
                || definition.getFunctions().stream().anyMatch(function -> function.containsDecorator(AuthzCheckC3Decorator.class));
        return declares
                ? Future.succeededFuture(false)
                : entries.isUncheckedUntilDeclared(entryId)
                         .onSuccess(kept -> {
                             if (kept) {
                                 log.info("The service {} declares no authorization and was deployed before services declared it;"
                                                  + " it stays served unchecked until its project is synced again", entryId);
                             }
                         });
    }
}
