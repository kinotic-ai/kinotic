package org.kinotic.domain.internal.api.services;

import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.OrganizationLoginLink;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.internal.api.repositories.OrganizationRepository;
import org.kinotic.domain.internal.api.repositories.ParticipantIdentityRepository;
import org.kinotic.domain.api.model.security.identity.OrganizationParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.ParticipantIdentity;
import org.kinotic.domain.api.utils.DomainUtil;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;

@Component
public class DefaultOrganizationService extends AbstractCrudService<Organization> implements OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final ParticipantIdentityRepository identityRepository;
    private final EmailService emailService;

    public DefaultOrganizationService(OrganizationRepository repository,
                                      ParticipantIdentityRepository identityRepository,
                                      EmailService emailService) {
        super(repository);
        this.organizationRepository = repository;
        this.identityRepository = identityRepository;
        this.emailService = emailService;
    }

    @Override
    protected Future<Void> beforeSave(Organization entity) {
        Validate.notNull(entity.getName(), "Organization name cannot be null");

        if (entity.getId() == null) {
            entity.setId(DomainUtil.newOrganizationId());
            entity.setSlug(DomainUtil.slugifyId(entity.getName()));
            // the slug names the organization where a person types its name, so it is held to the rules of an id
            DomainUtil.validateOrganizationId(entity.getSlug());
            entity.setCreated(new Date());
        }
        // Validate only; re-minting an update's id would silently write a new document
        DomainUtil.validateOrganizationId(entity.getId());

        entity.setUpdated(new Date());
        return Future.succeededFuture();
    }

    /**
     * Creates a new organization under a new random id. Fails with {@link AlreadyExistsException} if another
     * organization's name has the same slug, rather than creating a second organization of that name.
     */
    @Override
    public Future<Organization> create(Organization entity) {
        Validate.notBlank(entity.getName(), "Organization name cannot be null");
        entity.setId(null);
        return beforeSave(entity)
                .compose(v -> organizationRepository.claimSlug(entity.getSlug(), entity.getId())
                                                    .recover(err -> Future.failedFuture(err instanceof AlreadyExistsException
                                                            ? new AlreadyExistsException("An organization named '" + entity.getName() + "' already exists")
                                                            : err)))
                // createSync, so a person who signs up and types the name at the login finds the organization at once
                .compose(v -> repository.createSync(entity)
                                        .recover(err -> organizationRepository.releaseSlug(entity.getSlug(), entity.getId())
                                                                              .transform(released -> Future.failedFuture(err))));
    }

    @Override
    public Future<Organization> findByName(String name) {
        Validate.notBlank(name, "name cannot be blank");
        String slug;
        try {
            slug = DomainUtil.slugifyId(name);
        } catch (IllegalArgumentException e) {
            slug = null;
        }
        return slug == null ? Future.succeededFuture() : organizationRepository.findBySlug(slug);
    }

    // Releases the organization's slug before the organization is deleted, so a delete that fails part way and is
    // retried still finds the slug to release
    @Override
    protected Future<Void> beforeDelete(String id) {
        return findById(id).compose(organization -> organization != null && organization.getSlug() != null
                ? organizationRepository.releaseSlug(organization.getSlug(), id)
                : Future.succeededFuture());
    }

    @Override
    public Future<List<OrganizationLoginLink>> sendOrganizationsEmail(String email) {
        Validate.notBlank(email, "email cannot be blank");
        return identityRepository.findOrganizationUsersByEmail(email)
                                 .compose(users -> findAllById(users.stream()
                                                                    .filter(ParticipantIdentity::isEnabled)
                                                                    .map(OrganizationParticipantIdentity::getOrganizationId)
                                                                    .toList()))
                                 .compose(organizations -> emailService.sendOrganizationsEmail(email, organizations));
    }
}
