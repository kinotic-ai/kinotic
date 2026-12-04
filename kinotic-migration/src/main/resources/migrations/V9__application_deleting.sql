-- Whether an application is being deleted: its delete job sets it first, and from then on a request
-- to make something new for the application is refused and its login admits no one.
ALTER TABLE kinotic_application ADD COLUMN deleting BOOLEAN;
