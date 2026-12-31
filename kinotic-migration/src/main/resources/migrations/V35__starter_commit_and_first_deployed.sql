-- The commit a project's repository was initialized with, and when the project's first deployment of any other commit
-- began. A project created before these columns existed has no starter commit, so its next deployment is its first.
ALTER TABLE kinotic_project ADD COLUMN starterCommitSha KEYWORD;
ALTER TABLE kinotic_project_deployment ADD COLUMN firstDeployed DATE;
