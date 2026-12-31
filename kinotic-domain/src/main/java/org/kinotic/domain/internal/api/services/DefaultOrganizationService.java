package org.kinotic.domain.internal.api.services;

import io.vertx.core.Future;
import lombok.extern.slf4j.Slf4j;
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

import java.io.IOException;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeoutException;
import java.util.function.Function;

@Slf4j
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
            // the slug names the organization where a person types its name, so it is held to the rules of an id;
            // checked before the id is set, so a name refused here leaves the organization without one
            DomainUtil.validateOrganizationId(DomainUtil.slugifyId(entity.getName()));
            entity.setId(DomainUtil.newOrganizationId());
            entity.setCreated(new Date());
        }
        // Validate only; re-minting an update's id would silently write a new document
        DomainUtil.validateOrganizationId(entity.getId());

        entity.setUpdated(new Date());
        return Future.succeededFuture();
    }

    /**
     * Creates a new organization under a new random id. Fails with {@link AlreadyExistsException} if another
     * organization's name has the same slug, rather than creating a second organization of that name. A create that
     * fails having stored nothing leaves the organization without an id, so saving it again creates it again.
     */
    @Override
    public Future<Organization> create(Organization entity) {
        return createClaimed(entity, repository::create);
    }

    /** As {@link #create}, and the organization is searchable once the future completes. */
    @Override
    public Future<Organization> createSync(Organization entity) {
        return createClaimed(entity, repository::createSync);
    }

    /** Saves the organization, or creates it as {@link #create} does when it has no id. */
    @Override
    public Future<Organization> save(Organization entity) {
        return entity.getId() == null ? create(entity) : super.save(entity);
    }

    /** As {@link #save}, and the organization is searchable once the future completes. */
    @Override
    public Future<Organization> saveSync(Organization entity) {
        return entity.getId() == null ? createSync(entity) : super.saveSync(entity);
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

    private Future<Organization> createClaimed(Organization entity, Function<Organization, Future<Organization>> write) {
        Validate.notBlank(entity.getName(), "Organization name cannot be null");
        entity.setId(null);
        return beforeSave(entity).compose(v -> {
            String id = entity.getId();
            // an id left on the caller's organization would send a save of it to the update, which claims no name, so
            // a create that stored nothing takes it back; one whose write got no answer keeps it with its claim
            return organizationRepository.claimSlug(DomainUtil.slugifyId(entity.getName()), id)
                                         .recover(err -> {
                                             entity.setId(null);
                                             return Future.failedFuture(err instanceof AlreadyExistsException
                                                     ? new AlreadyExistsException("An organization named '" + entity.getName() + "' already exists")
                                                     : err);
                                         })
                                         .compose(claimed -> write.apply(entity)
                                                                  .recover(err -> {
                                                                      Future<Organization> ret;
                                                                      if (writeRefused(err)) {
                                                                          entity.setId(null);
                                                                          ret = organizationRepository.releaseSlugs(id)
                                                                                                      .onFailure(releaseErr -> log.warn("Could not release the name of organization {}, which was not created: {}",
                                                                                                                                        id, releaseErr.getMessage()))
                                                                                                      .transform(released -> Future.failedFuture(err));
                                                                      } else {
                                                                          ret = Future.failedFuture(err);
                                                                      }
                                                                      return ret;
                                                                  }));
        });
    }

    // A write that got no answer, a lost connection or a timeout, may still have stored the organization, so its
    // claim stays: freeing the name would let a retry create a second organization of it. A claim whose organization
    // never appears is taken over as abandoned by the next create of the name
    private static boolean writeRefused(Throwable err) {
        boolean ret = true;
        for (Throwable cause = err; cause != null && ret; cause = cause.getCause()) {
            ret = !(cause instanceof IOException || cause instanceof TimeoutException);
        }
        return ret;
    }

    /** Deletes the organization and frees its name. Deleting an organization that is gone frees any name it still holds. */
    @Override
    public Future<Void> deleteById(String id) {
        return releasedAfter(id, super.deleteById(id));
    }

    /** As {@link #deleteById}, and the organization is gone from searches once the future completes. */
    @Override
    public Future<Void> deleteByIdSync(String id) {
        return releasedAfter(id, super.deleteByIdSync(id));
    }

    // the name is freed only once the organization is gone, so a delete that fails leaves it found by its name
    private Future<Void> releasedAfter(String id, Future<Void> deletion) {
        return deletion.recover(err -> CrudServiceTemplate.isMissingDocument(err) ? Future.succeededFuture() : Future.failedFuture(err))
                       .compose(v -> organizationRepository.releaseSlugs(id));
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
