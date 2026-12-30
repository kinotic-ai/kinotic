-- How many of an organization's users built with Kin, and how many of them came back for another session. The next
-- hourly rollup counts them for every organization from the builder conversations still kept.
ALTER TABLE kinotic_organization_activity ADD COLUMN builderCount LONG;
ALTER TABLE kinotic_organization_activity ADD COLUMN returningBuilderCount LONG;
