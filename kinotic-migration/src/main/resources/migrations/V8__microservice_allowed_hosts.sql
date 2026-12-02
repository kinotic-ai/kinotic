-- The destinations beyond the app server a project's microservices may reach: each microservice
-- artifact a sync reports carries them, and each microservice deployment records the ones its
-- workload was started with.
ALTER TABLE kinotic_project_deployment ADD COLUMN artifacts OBJECT (microservices OBJECT (allowedHosts KEYWORD));
ALTER TABLE kinotic_microservice_deployment ADD COLUMN allowedHosts KEYWORD;
