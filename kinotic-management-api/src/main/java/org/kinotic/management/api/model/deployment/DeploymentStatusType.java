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
     * The last check of a UI's site did not find it serving the published commit; the site is checked again.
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
     * The last check of a UI's site reported it serving the published commit.
     */
    READY,

    /**
     * The last deployed commit no longer contains the UI. Its site keeps serving until the
     * deployment is removed, and a commit that brings the UI back adopts it.
     */
    ORPHANED,

    /**
     * The last attempt failed; the status message says why.
     */
    FAILED
}
