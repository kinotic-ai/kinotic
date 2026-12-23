-- A demonstration server's projects were all created on its Gitea.
UPDATE kinotic_project SET repoHost = 'GITEA' WHERE repoHost != 'GITEA' WITH REFRESH ;
