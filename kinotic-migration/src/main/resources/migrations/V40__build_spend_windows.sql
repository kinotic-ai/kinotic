-- What Kin's builds for an organization cost in the 7 and the 30 days before the rollup. The next hourly rollup adds
-- them up for every organization from the builder conversations still kept. buildSpendThisWeekMicroDollars stays
-- mapped and unused.
ALTER TABLE kinotic_organization_activity ADD COLUMN buildSpendLast7DaysMicroDollars LONG;
ALTER TABLE kinotic_organization_activity ADD COLUMN buildSpendLast30DaysMicroDollars LONG;
