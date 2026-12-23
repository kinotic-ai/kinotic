package org.kinotic.management.internal.api.services;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Validate;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.core.api.crud.Sort;
import org.kinotic.core.api.security.SecurityContext;
import org.kinotic.domain.api.model.security.participant.OrganizationParticipant;
import org.kinotic.domain.api.utils.CursorPaging;
import org.kinotic.domain.api.utils.DomainUtil;
import org.kinotic.management.api.model.alert.Alert;
import org.kinotic.management.api.model.alert.AlertType;
import org.kinotic.management.api.model.alert.VulnerabilityAlert;
import org.kinotic.management.api.model.vulnerability.VulnerabilityFinding;
import org.kinotic.management.api.repositories.AlertRepository;
import org.kinotic.management.api.services.AlertService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DefaultAlertService implements AlertService {

    private static final int PROJECT_PAGE_SIZE = 1_000;

    private static final Comparator<VulnerabilityAlert> MOST_SEVERE_FIRST =
            Comparator.comparing(VulnerabilityAlert::getFinding, VulnerabilityFinding.MOST_SEVERE_FIRST);

    private final SecurityContext securityContext;
    private final AlertRepository alertRepository;

    @Override
    public Future<List<VulnerabilityAlert>> findVulnerabilitiesMostSevereFirst(String projectId) {
        Validate.notBlank(projectId, "projectId is required");
        String organizationId = requireOrganizationId();
        return CursorPaging.readAll(pageable -> alertRepository.findAllVulnerabilitiesForProject(projectId, organizationId, pageable),
                                  PROJECT_PAGE_SIZE,
                                  Sort.by("id"))
                         .map(found -> {
                             List<VulnerabilityAlert> ret = new ArrayList<>(found);
                             ret.sort(MOST_SEVERE_FIRST);
                             return ret;
                         });
    }

    @Override
    public Future<Page<Alert>> findAll(List<AlertType> types, Pageable pageable) {
        Validate.notNull(pageable, "pageable is required");
        return alertRepository.findAllOfTypes(requireOrganizationId(), types, pageable);
    }

    @Override
    public Future<Page<Alert>> findAllForApplication(String applicationId, List<AlertType> types, Pageable pageable) {
        Validate.notBlank(applicationId, "applicationId is required");
        Validate.notNull(pageable, "pageable is required");
        return alertRepository.findAllOfTypesForApplication(applicationId, requireOrganizationId(), types, pageable);
    }

    @Override
    public Future<Page<Alert>> findAllForProject(String projectId, List<AlertType> types, Pageable pageable) {
        Validate.notBlank(projectId, "projectId is required");
        Validate.notNull(pageable, "pageable is required");
        return alertRepository.findAllOfTypesForProject(projectId, requireOrganizationId(), types, pageable);
    }

    @Override
    public Future<Long> countUnacknowledged(List<AlertType> types) {
        return alertRepository.countUnacknowledged(requireOrganizationId(), types);
    }

    @Override
    public Future<Long> countUnacknowledgedForApplication(String applicationId, List<AlertType> types) {
        Validate.notBlank(applicationId, "applicationId is required");
        return alertRepository.countUnacknowledgedForApplication(applicationId, requireOrganizationId(), types);
    }

    @Override
    public Future<Long> countUnacknowledgedForProject(String projectId, List<AlertType> types) {
        Validate.notBlank(projectId, "projectId is required");
        return alertRepository.countUnacknowledgedForProject(projectId, requireOrganizationId(), types);
    }

    @Override
    public Future<Void> acknowledge(String alertId) {
        Validate.notBlank(alertId, "alertId is required");
        String organizationId = requireOrganizationId();
        return alertRepository.findById(alertId, organizationId)
                .map(alert -> DomainUtil.requireOwned(alert, organizationId, "Alert not found."))
                .compose(alert -> alertRepository.acknowledge(alert.getId(), organizationId));
    }

    private String requireOrganizationId() {
        // ApplicationParticipant is a sibling type, so app end-users are rejected here.
        return securityContext.requireParticipant(OrganizationParticipant.class).getOrganizationId();
    }

}
