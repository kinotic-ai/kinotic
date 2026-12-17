package org.kinotic.domain.internal.api.repositories;

import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import io.vertx.core.Future;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.security.PendingInvite;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

@Component
public class PendingInviteRepository extends AbstractTokenVerificationRepository<PendingInvite> {

    public PendingInviteRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_pending_invite", PendingInvite.class, crudServiceTemplate);
    }

    /** The live (unexpired) invitation of {@code email} into the scope, or {@code null} when none is pending. */
    public Future<PendingInvite> findByEmailAndScope(String email,
                                                     String organizationId,
                                                     String applicationId) {
        return findFirst(b -> b.query(composeFilter(
                termFilter("email", DomainUtil.normalizeEmail(email)),
                scopeFilter(organizationId, applicationId),
                notExpiredFilter())));
    }

    /**
     * Lists the live (unexpired) invitations for the given scope. Expired records are excluded
     * here rather than deleted — physical cleanup still happens on consumption via
     * {@link #findValidByToken}.
     */
    public Future<Page<PendingInvite>> findByScope(String organizationId,
                                                   String applicationId,
                                                   Pageable pageable) {
        return findAll(pageable, b -> b.query(composeFilter(
                scopeFilter(organizationId, applicationId),
                notExpiredFilter())));
    }

    /**
     * Deletes every invitation into application {@code applicationId}, live or expired, visible to search when the
     * future completes. Fails when one was left, such as one being accepted while the request ran; the others are
     * deleted all the same.
     */
    public Future<Void> deleteAllForApplication(String organizationId, String applicationId) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        // a null applicationId would select the organization's own invitations
        Validate.notBlank(applicationId, "applicationId cannot be blank");
        return crudServiceTemplate.deleteByQuerySync(indexName, b -> b.query(scopeFilter(organizationId, applicationId)));
    }

    /**
     * Deletes every invitation into organization {@code organizationId} and into each of its applications, live or
     * expired, visible to search when the future completes. Fails when one was left, such as one being accepted
     * while the request ran; the others are deleted all the same.
     */
    public Future<Void> deleteAllForOrganization(String organizationId) {
        Validate.notBlank(organizationId, "organizationId cannot be blank");
        return crudServiceTemplate.deleteByQuerySync(indexName, b -> b.query(termFilter("organizationId", organizationId)));
    }

    /**
     * Structural scope filter: {@code organizationId} is always set on an invite;
     * {@code applicationId} null means an org-member invite, set means an app-member invite.
     */
    private Query scopeFilter(String organizationId, String applicationId) {
        if (applicationId == null) {
            return composeFilter(
                    termFilter("organizationId", organizationId),
                    missingFilter("applicationId"));
        }
        return composeFilter(
                termFilter("organizationId", organizationId),
                termFilter("applicationId", applicationId));
    }

    private Query notExpiredFilter() {
        return Query.of(q -> q.range(r -> r.date(d -> d.field("expiresAt").gt("now"))));
    }
}
