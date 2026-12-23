-- When the daily rollup first counted a project of the organization.
ALTER TABLE kinotic_organization_activity ADD COLUMN firstProjectCreated DATE;
