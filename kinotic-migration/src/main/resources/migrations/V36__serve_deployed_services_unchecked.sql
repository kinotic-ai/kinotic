-- The services applications deployed before services declared their authorization: each is served with no check,
-- as it was, until its project next publishes its contract, which then declares what each function requires.
-- Only an application's entry holds an applicationId, so the system's own services are left checked.
UPDATE kinotic_service_directory SET uncheckedUntilDeclared = true WHERE applicationId > '' WITH REFRESH ;
