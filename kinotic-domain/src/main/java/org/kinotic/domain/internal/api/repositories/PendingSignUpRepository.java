package org.kinotic.domain.internal.api.repositories;

import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import io.vertx.core.Future;
import org.kinotic.core.api.crud.CursorPageable;
import org.kinotic.core.api.crud.Page;
import org.kinotic.domain.api.model.security.AuthType;
import org.kinotic.domain.api.model.security.PendingSignUp;
import org.kinotic.domain.internal.api.services.CrudServiceTemplate;
import org.springframework.stereotype.Component;

/**
 * Persistence for {@link PendingSignUp} records: email lookup plus the token-based, single-use,
 * expiry-aware consumption inherited from {@link AbstractTokenVerificationRepository}, over one
 * index serving every sign-up flow.
 */
@Component
public class PendingSignUpRepository extends AbstractTokenVerificationRepository<PendingSignUp> {

    public PendingSignUpRepository(CrudServiceTemplate crudServiceTemplate) {
        super("kinotic_pending_signup", PendingSignUp.class, crudServiceTemplate);
    }

    /** Finds a pending sign-up by email, or {@code null} — used to block duplicate submissions. */
    public Future<PendingSignUp> findByEmail(String email) {
        return findFirst(b -> b.query(termFilter("email", email)));
    }

    /** A page of the OIDC sign-ups whose token expired before the sign-up was completed. */
    public Future<Page<PendingSignUp>> findExpiredOidc(CursorPageable pageable) {
        return findAll(pageable, b -> b.query(composeFilter(termFilter("authType", AuthType.OIDC.name()),
                                                            Query.of(q -> q.range(r -> r.date(d -> d.field("expiresAt").lt("now")))))));
    }
}
