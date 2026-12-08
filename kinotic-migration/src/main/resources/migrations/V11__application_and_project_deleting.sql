-- Whether an application is being deleted: its delete job sets it first, and from then on a request
-- to make something new for the application is refused and its login admits no one.
ALTER TABLE kinotic_application ADD COLUMN deleting BOOLEAN;

-- Whether a project is being deleted: its delete job sets it first, and from then on a write of the
-- project, of its entity definitions or named queries, and a run of its migrations are refused.
ALTER TABLE kinotic_project ADD COLUMN deleting BOOLEAN;
