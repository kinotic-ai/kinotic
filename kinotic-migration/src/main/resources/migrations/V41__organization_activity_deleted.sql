-- When an organization was deleted; its activity stays for the system's customer insights without what identifies a
-- person.
ALTER TABLE kinotic_organization_activity ADD COLUMN deleted DATE;
-- The id an organization's delete moves its activity and sign-up to, marked on the organization's own records first, so
-- a delete started again after a failure moves them to the same id.
ALTER TABLE kinotic_organization_activity ADD COLUMN anonymizedAs KEYWORD;
ALTER TABLE kinotic_organization_sign_up ADD COLUMN anonymizedAs KEYWORD;
