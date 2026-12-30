-- The destinations beyond the app server a project's microservices may reach: each microservice
-- artifact a sync reports carries them, and each microservice deployment records the ones its
-- workload was started with. A workload keeps the tenant-declared ones apart from the rest of its
-- network policy, since a node admits them only at public addresses.
ALTER TABLE kinotic_project_deployment ADD COLUMN artifacts OBJECT (microservices OBJECT (allowedHosts KEYWORD));
ALTER TABLE kinotic_microservice_deployment ADD COLUMN allowedHosts KEYWORD;
ALTER TABLE kinotic_workload ADD COLUMN network OBJECT (publicHosts KEYWORD);
