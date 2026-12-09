-- A group of an application's users (Group): the application it belongs to, which a group of an organization's
-- members lacks, and whether it is the application's default group, the one every user of the application joins
-- when created.
ALTER TABLE kinotic_group ADD COLUMN applicationId KEYWORD;
ALTER TABLE kinotic_group ADD COLUMN defaultGroup BOOLEAN;
