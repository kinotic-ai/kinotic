package org.kinotic.domain.internal.api.services;

import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.exceptions.AlreadyExistsException;
import org.kinotic.domain.api.model.Organization;
import org.kinotic.domain.api.model.OrganizationLoginLink;
import org.kinotic.domain.api.services.OrganizationService;
import org.kinotic.domain.internal.api.model.OrganizationSlug;
import org.kinotic.domain.internal.api.repositories.OrganizationRepository;
import org.kinotic.domain.internal.api.repositories.OrganizationSlugRepository;
import org.kinotic.domain.internal.api.repositories.ParticipantIdentityRepository;
import org.kinotic.domain.api.model.security.identity.OrganizationParticipantIdentity;
import org.kinotic.domain.api.model.security.identity.ParticipantIdentity;
import org.kinotic.domain.api.utils.DomainUtil;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;

@Component
public class DefaultOrganizationService extends AbstractCrudService<Organization> implements OrganizationService {

    private final OrganizationSlugRepository slugRepository;
    private final ParticipantIdentityRepository identityRepository;
    private final EmailService emailService;

    public DefaultOrganizationService(OrganizationRepository repository,
                                      OrganizationSlugRepository slugRepository,
                                      ParticipantIdentityRepository identityRepository,
                                      EmailService emailService) {
        super(repository);
        this.slugRepository = slugRepository;
        this.identityRepository = identityRepository;
        this.emailService = emailService;
    }

    @Override
    protected Future<Void> beforeSave(Organization entity) {
        Validate.notNull(entity.getName(), "Organization name cannot be null");

        if (entity.getId() == null) {
            entity.setId(DomainUtil.newOrganizationId());
            entity.setCreated(new Date());
        }
        // Validate only; re-minting an update's id would silently write a new document
        DomainUtil.validateOrganizationId(entity.getId());
        // the slug names the organization where a person types its name, so it is held to the rules of an id
        DomainUtil.validateOrganizationId(DomainUtil.slugifyId(entity.getName()));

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
                .compose(v -> claimSlug(entity))
                .compose(slug -> repository.create(entity)
                                           .recover(err -> slugRepository.deleteById(slug.getId())
                                                                         .transform(v -> Future.failedFuture(err))));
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
        Future<Organization> ret;
        if (slug == null) {
            ret = Future.succeededFuture();
        } else {
            String typed = slug;
            ret = slugRepository.findById(slug)
                                .compose(claim -> claim != null
                                        ? findById(claim.getOrganizationId())
                                        // an organization whose id is the slug of its name holds no claim
                                        : findById(typed));
        }
        return ret;
    }

    // Releases the organization's slug before the organization is deleted, so a delete that fails part way and is
    // retried still finds the name to release; the claim is checked to be the organization's own, since a new
    // organization may have claimed the slug in between
    @Override
    protected Future<Void> beforeDelete(String id) {
        return findById(id).compose(organization -> {
            Future<Void> ret;
            if (organization == null) {
                ret = Future.succeededFuture();
            } else {
                String slug = DomainUtil.slugifyId(organization.getName());
                ret = slugRepository.findById(slug)
                                    .compose(claim -> claim != null && id.equals(claim.getOrganizationId())
                                            ? slugRepository.deleteByIdSync(slug)
                                            : Future.succeededFuture());
            }
            return ret;
        });
    }

    // An organization whose id is the slug of its name holds the slug by its id, so a name is free only when neither
    // such an organization nor a claim holds its slug
    private Future<OrganizationSlug> claimSlug(Organization organization) {
        String slug = DomainUtil.slugifyId(organization.getName());
        AlreadyExistsException taken = new AlreadyExistsException("An organization named '" + organization.getName() + "' already exists");
        return repository.findById(slug)
                         .compose(holder -> holder != null
                                 ? Future.<OrganizationSlug>failedFuture(taken)
                                 : slugRepository.create(new OrganizationSlug().setId(slug)
                                                                               .setOrganizationId(organization.getId())
                                                                               .setCreated(new Date()))
                                                 .recover(err -> Future.failedFuture(err instanceof AlreadyExistsException ? taken : err)));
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
