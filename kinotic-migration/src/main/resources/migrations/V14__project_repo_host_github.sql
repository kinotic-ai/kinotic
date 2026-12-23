-- Every other project created before its host was recorded is on GitHub; a demonstration server's are GITEA already.
UPDATE kinotic_project SET repoHost = 'GITHUB' WHERE repoHost != 'GITEA' WITH REFRESH ;
