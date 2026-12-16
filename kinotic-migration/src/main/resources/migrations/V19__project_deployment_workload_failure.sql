-- Why a deployment's sync or SBOM workload failed, as the workload reported it before it exited.
-- The report names its workload, so a deployment run only ever reads its own workload's reason.
ALTER TABLE kinotic_project_deployment ADD COLUMN workloadFailure OBJECT (workloadId KEYWORD, reason TEXT);
