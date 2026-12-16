-- Why a workload's run failed, as the workload reported it before it exited.
ALTER TABLE kinotic_workload ADD COLUMN failureReason TEXT;
