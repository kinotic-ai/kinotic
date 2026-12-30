-- Why a workload's run failed: what sort of failure it was, and the error the node or the server met
-- in its own words. A run that ended before this column existed has none.
ALTER TABLE kinotic_workload ADD COLUMN failure OBJECT (type KEYWORD, message TEXT);

-- What a workload is for, which decides the secrets its node is issued for each start of its VM, and
-- how often and when the node starts a detached workload's VM again. A workload placed before these
-- columns existed has no type and has not been restarted.
ALTER TABLE kinotic_workload ADD COLUMN type KEYWORD;
ALTER TABLE kinotic_workload ADD COLUMN restartCount INTEGER;
ALTER TABLE kinotic_workload ADD COLUMN restartAt DATE;
