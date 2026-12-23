package org.kinotic.management.api.model.deployment;

/**
 * The lifecycle states a {@link DeploymentStatus} carries. One set serves every deployed
 * thing the platform records: a project's deployment, a microservice's VM and a UI's site.
 * Each uses the states that apply to it.
 */
public enum DeploymentStatusType {

    /**
     * A project's deployment job is running.
     */
    DEPLOYING,

    /**
     * A UI's site does not yet serve the published commit.
     */
    PROVISIONING,

    /**
     * A project's last deployment succeeded and its workloads run.
     */
    RUNNING,

    /**
     * A microservice's VM is up, running the artifact as of the commit the deployment was
     * last ensured for.
     */
    DEPLOYED,

    /**
     * A UI's site serves the published commit.
     */
    READY,

    /**
     * The last deployed commit no longer contains the microservice or UI. A microservice's VM is
     * stopped and a UI's site keeps serving, until the deployment is removed or a commit brings
     * the artifact back.
     */
    ORPHANED,

    /**
     * The last attempt failed; the status message says why.
     */
    FAILED
}
