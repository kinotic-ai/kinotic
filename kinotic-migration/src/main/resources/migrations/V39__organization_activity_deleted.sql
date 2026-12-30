-- When an organization was deleted; its activity stays for the system's customer insights without what identifies a
-- person.
ALTER TABLE kinotic_organization_activity ADD COLUMN deleted DATE;
