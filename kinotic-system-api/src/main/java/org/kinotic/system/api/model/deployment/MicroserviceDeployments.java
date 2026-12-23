package org.kinotic.system.api.model.deployment;

import org.kinotic.management.api.model.deployment.MicroserviceDeployment;

import java.util.List;

/**
 * The microservice deployments a deployment run left the project with, one per microservice of the
 * deployed commit, ordered by name.
 *
 * @param deployments the project's microservice deployments after the run
 */
public record MicroserviceDeployments(List<MicroserviceDeployment> deployments) {}
