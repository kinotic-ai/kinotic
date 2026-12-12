-- Where a project's repository is hosted, GITHUB or GITEA: an organization that has linked GitHub creates its projects'
-- repositories there, any other organization on the system's Gitea server where the deployment runs one.
ALTER TABLE kinotic_project ADD COLUMN repoHost KEYWORD;
