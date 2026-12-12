-- Why a workload's run failed: what sort of failure it was, and the error the node or the server met
-- in its own words. A run that ended before this column existed has none.
ALTER TABLE kinotic_workload ADD COLUMN failure OBJECT (type KEYWORD, message TEXT);
