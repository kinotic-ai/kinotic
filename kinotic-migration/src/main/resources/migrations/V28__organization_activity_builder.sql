-- What Kin's builds for each organization came to, from the reviews of its builder conversations and its build
-- spend, on the organization's activity (OrganizationActivity).
ALTER TABLE kinotic_organization_activity ADD COLUMN builderTurnsLast7Days LONG;
ALTER TABLE kinotic_organization_activity ADD COLUMN builderTurnsLast30Days LONG;
ALTER TABLE kinotic_organization_activity ADD COLUMN flaggedBuilderTurnsLast7Days LONG;
ALTER TABLE kinotic_organization_activity ADD COLUMN flaggedBuilderTurnsLast30Days LONG;
ALTER TABLE kinotic_organization_activity ADD COLUMN builderTokensLast7Days LONG;
ALTER TABLE kinotic_organization_activity ADD COLUMN builderTokensLast30Days LONG;
ALTER TABLE kinotic_organization_activity ADD COLUMN buildSpendThisWeekMicroDollars LONG;
ALTER TABLE kinotic_organization_activity ADD COLUMN firstBuiltWithKin DATE;
