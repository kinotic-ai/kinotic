package org.kinotic.system.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.management.api.model.alert.Alert;
import org.kinotic.management.api.repositories.SystemAlertRepository;
import org.kinotic.management.api.model.alert.VerificationEmailFailedAlert;
import org.kinotic.domain.api.services.security.SignUpService;
import org.kinotic.system.api.services.SystemAlertService;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DefaultSystemAlertService implements SystemAlertService {

    private final SystemAlertRepository alertRepository;
    private final SignUpService signUpService;

    @Override
    public Future<Page<Alert>> findAll(Pageable pageable) {
        Validate.notNull(pageable, "pageable is required");
        return alertRepository.findAll(pageable);
    }

    @Override
    public Future<Long> countUnacknowledged() {
        return alertRepository.countUnacknowledged();
    }

    @Override
    public Future<Void> acknowledge(String alertId) {
        Validate.notBlank(alertId, "alertId is required");
        return alertRepository.acknowledge(alertId);
    }

    @Override
    public Future<Void> resendVerificationEmail(String alertId) {
        Validate.notBlank(alertId, "alertId is required");
        return alertRepository.findById(alertId)
                .compose(alert -> {
                    Future<Void> ret;
                    if (alert instanceof VerificationEmailFailedAlert failed) {
                        ret = signUpService.resendVerificationEmail(failed.getSubjectId());
                    } else {
                        ret = Future.failedFuture(new IllegalArgumentException("No alert of a verification email has the id " + alertId));
                    }
                    return ret;
                });
    }

}
