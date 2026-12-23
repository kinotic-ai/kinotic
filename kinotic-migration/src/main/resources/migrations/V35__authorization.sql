-- The authorization store of the system or of one application (AuthzStore): the model the directory implies
-- for it, reconciled to the model the engine runs. The system's row exists before any server does.
CREATE TABLE IF NOT EXISTS kinotic_authz_store (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    engineStoreId KEYWORD,
    engineModelId KEYWORD,
    state OBJECT (conditions OBJECT (type KEYWORD, message TEXT, since DATE), parent KEYWORD, dirty BOOLEAN, dirtyAt LONG, unrecorded JSON NOT INDEXED, desired OBJECT (hash KEYWORD), observed OBJECT (hash KEYWORD), generation LONG, observedGeneration LONG, desiredAt LONG, deletionRequested DATE, reconciled BOOLEAN)
);

INSERT INTO kinotic_authz_store (id) VALUES ('system') WITH REFRESH, DOCUMENT_ID 'system';

-- A custom role of an organization or of one of its applications (Role): a name and a description for the
-- bundle of permissions the role is in the authorization engine, where its grants are made. The built-in roles
-- have no row.
CREATE TABLE IF NOT EXISTS kinotic_role (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    tenantAssignable BOOLEAN,
    name KEYWORD,
    description TEXT,
    created DATE,
    updated DATE
);

-- A group of an organization's members (Group): a name and a description for the membership the group has
-- in the authorization engine, where a grant made to the group reaches its members.
CREATE TABLE IF NOT EXISTS kinotic_group (
    id KEYWORD,
    organizationId KEYWORD,
    name KEYWORD,
    description TEXT,
    created DATE,
    updated DATE
);

-- What a service's contract declares for authorization, kept with its directory entry: the object types its
-- permissions are checked on, the type those are placed under, and the permissions themselves.
ALTER TABLE kinotic_service_directory ADD COLUMN authzTypes KEYWORD;
ALTER TABLE kinotic_service_directory ADD COLUMN authzParent KEYWORD;
ALTER TABLE kinotic_service_directory ADD COLUMN authzPermissions KEYWORD;

-- Set on the entry of a service deployed before services declared their authorization, and removed when its
-- contract is published with a declaration.
ALTER TABLE kinotic_service_directory ADD COLUMN uncheckedUntilDeclared BOOLEAN;
