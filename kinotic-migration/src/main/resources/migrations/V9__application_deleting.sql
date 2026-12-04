-- Whether an application is being deleted: its delete job sets it first, and from then on nothing
-- new is made for the application and its login admits no one.
ALTER TABLE kinotic_application ADD COLUMN deleting BOOLEAN;
