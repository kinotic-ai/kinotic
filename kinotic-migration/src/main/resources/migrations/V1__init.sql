-- Create the application table if it does not exist
CREATE TABLE IF NOT EXISTS kinotic_application (
    id KEYWORD,
    organizationId KEYWORD,
    name KEYWORD,
    description TEXT,
    tenantManagement KEYWORD,
    primaryUiId KEYWORD,
    primaryUiUrl KEYWORD,
    updated DATE
);

-- Tenant (Tenant): a tenant of an application whose tenants its administrators manage. Its id is the
-- tenantId its users carry and the first name of the tenant's site labels,
-- <id>--<applicationId>--<uiName>, where the tenant's users sign in. An application whose tenants the
-- platform manages has no rows here.
CREATE TABLE IF NOT EXISTS kinotic_tenant (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    name KEYWORD,
    description TEXT,
    created DATE,
    updated DATE
);

-- Create the named_query_service_definition table if it does not exist
CREATE TABLE IF NOT EXISTS kinotic_named_query_service_definition (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    projectId KEYWORD,
    entityDefinitionName KEYWORD,
    namedQueries JSON NOT INDEXED
);

-- Create the project table if it does not exist.
-- repoFullName / repoId / repoDefaultBranch are stamped by the GitHub repo provisioner
-- when the project is created; every project is backed by a GitHub repo.
CREATE TABLE IF NOT EXISTS kinotic_project (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    name KEYWORD,
    description TEXT,
    sourceOfTruth KEYWORD,
    repoFullName KEYWORD,
    repoId LONG,
    repoDefaultBranch KEYWORD,
    repoPrivate BOOLEAN,
    repoConnectionStatus KEYWORD,
    updated DATE
);

-- Deployment state per project: which node holds the checkout, which workload serves it, and
-- the reconcile contract every watched record carries: state.conditions (what the platform
-- inferred beside what the record's owner reported), state.parent (the record it belongs to) and
-- state.dirty/dirtyAt (whether its last write has been seen by the reconcile master),
-- state.unrecorded (the ledger entries of its writes not yet in kinotic_watch_event), and for a
-- reconcilable record what it should be (state.desired, the commit its last push asked for), what
-- it is (state.observed, the phase it is in and the commit it serves), the generations that tie
-- the two, deletionRequested and reconciled. failureMessage keeps the reason a deployment failed.
-- sbomGenerated says whether the project's SBOM, its kinotic_project_dependencies row, lists the
-- dependencies artifacts lists; a sync that reports other dependencies clears it. One row per
-- project; id equals the projectId.
CREATE TABLE IF NOT EXISTS kinotic_project_deployment (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    nodeId KEYWORD,
    hostDir KEYWORD,
    syncWorkloadId KEYWORD,
    uiPublishWorkloadId KEYWORD,
    sbomWorkloadId KEYWORD,
    syncMachineIdentityId KEYWORD,
    artifacts OBJECT (
        commitSha KEYWORD,
        microservices OBJECT (name KEYWORD, dir KEYWORD, entry KEYWORD),
        uis OBJECT (name KEYWORD, dir KEYWORD),
        dependencyHash KEYWORD
    ),
    sbomGenerated BOOLEAN,
    lastJobRunId KEYWORD,
    failureMessage TEXT,
    state OBJECT (conditions OBJECT (type KEYWORD, message TEXT, since DATE), parent KEYWORD, dirty BOOLEAN, dirtyAt LONG, unrecorded JSON NOT INDEXED, desired OBJECT (phase KEYWORD, commitSha KEYWORD), observed OBJECT (phase KEYWORD, commitSha KEYWORD), generation LONG, observedGeneration LONG, desiredAt LONG, deletionRequested DATE, reconciled BOOLEAN),
    created DATE,
    updated DATE
);

-- Each project's SBOM: the dependency tree of the lockfile a deployment read it from, current
-- while the project's kinotic_project_deployment row has sbomGenerated set. packages lists every
-- installed package version as a package URL and is indexed, so the projects holding a package
-- are one term query; direct, development and optional are positions in packages, and edges holds
-- [dependent, dependency] position pairs, read whole and never searched. dependencyHash is the
-- artifacts.dependencyHash of the checkout the tree was read from. One row per project; id equals
-- the projectId.
CREATE TABLE IF NOT EXISTS kinotic_project_dependencies (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    dependencyHash KEYWORD,
    packages KEYWORD,
    direct INTEGER NOT INDEXED,
    development INTEGER NOT INDEXED,
    optional INTEGER NOT INDEXED,
    edges JSON NOT INDEXED
);

-- The libraries each Kinotic server node runs, recorded when the node starts and deleted when it shuts down, or by
-- the next node to start when it left without; id is the node's Ignite id. packages, the package URL of each
-- library, is read whole and never searched.
CREATE TABLE IF NOT EXISTS kinotic_server_sbom (
    id KEYWORD,
    packages KEYWORD NOT INDEXED
);

-- Vulnerability advisories read from OSV, one row per advisory, shared by every organization.
-- packages lists the package URL, without a version, of every package the advisory affects, so
-- the advisories of an SBOM's packages are one terms query; affected holds which versions of each,
-- read whole and never searched. withdrawn is set once OSV withdraws the advisory.
CREATE TABLE IF NOT EXISTS kinotic_vulnerability_advisory (
    id KEYWORD,
    aliases KEYWORD,
    summary TEXT,
    type KEYWORD,
    severity KEYWORD,
    modified DATE,
    withdrawn DATE,
    packages KEYWORD,
    affected JSON NOT INDEXED
);

-- How far the advisories of each package ecosystem have been read from OSV; id is the ecosystem.
CREATE TABLE IF NOT EXISTS kinotic_osv_import_progress (
    id KEYWORD,
    syncedThrough DATE
);

-- The advisories affecting each project's SBOM, one row per project and advisory while the advisory
-- affects the SBOM; the rows of an organization are its vulnerability inbox. id is
-- <projectId>~<advisoryId>.
CREATE TABLE IF NOT EXISTS kinotic_vulnerability_alert (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    projectId KEYWORD,
    finding OBJECT (
        advisoryId KEYWORD,
        aliases KEYWORD,
        summary TEXT,
        type KEYWORD,
        severity KEYWORD,
        packages JSON NOT INDEXED
    ),
    created DATE,
    acknowledged BOOLEAN
);

-- Microservice deployments: one row per microservice artifact a project deployment has ensured.
-- state.desired is running the commit its project's last deployment asked for, or left as the
-- commit dropped it; failureMessage keeps why it is not running as it should; restartAt is when
-- a VM that exited is started again.
CREATE TABLE IF NOT EXISTS kinotic_microservice_deployment (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    projectId KEYWORD,
    name KEYWORD,
    workloadId KEYWORD,
    machineIdentityId KEYWORD,
    entryPoint KEYWORD,
    failureMessage TEXT,
    restartAt DATE,
    state OBJECT (conditions OBJECT (type KEYWORD, message TEXT, since DATE), parent KEYWORD, dirty BOOLEAN, dirtyAt LONG, unrecorded JSON NOT INDEXED, desired OBJECT (phase KEYWORD, commitSha KEYWORD), observed OBJECT (phase KEYWORD, commitSha KEYWORD), generation LONG, observedGeneration LONG, desiredAt LONG, deletionRequested DATE, reconciled BOOLEAN),
    created DATE,
    updated DATE
);

-- UI deployments: one row per UI artifact a project deployment has published, keyed by the
-- site's hostname label. state.desired is serving the commit its project's last deployment
-- published, or left as the commit dropped it; observation keeps what the site answered when
-- last checked.
CREATE TABLE IF NOT EXISTS kinotic_ui_deployment (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    projectId KEYWORD,
    name KEYWORD,
    url KEYWORD,
    observation TEXT,
    state OBJECT (conditions OBJECT (type KEYWORD, message TEXT, since DATE), parent KEYWORD, dirty BOOLEAN, dirtyAt LONG, unrecorded JSON NOT INDEXED, desired OBJECT (phase KEYWORD, commitSha KEYWORD), observed OBJECT (phase KEYWORD, commitSha KEYWORD), generation LONG, observedGeneration LONG, desiredAt LONG, deletionRequested DATE, reconciled BOOLEAN),
    created DATE,
    updated DATE
);

-- GitHub App installations: one row per Kinotic Org that has linked GitHub.
CREATE TABLE IF NOT EXISTS kinotic_github_app_installation (
    id KEYWORD,
    organizationId KEYWORD,
    githubInstallationId LONG,
    accountLogin KEYWORD,
    accountType KEYWORD,
    suspendedAt DATE,
    created DATE,
    updated DATE
);

-- Create the EntityDefinition table if it does not exist
CREATE TABLE IF NOT EXISTS kinotic_entity_definition (
    id KEYWORD,
    name KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    projectId KEYWORD,
    description TEXT,
    multiTenancyType KEYWORD,
    entityType KEYWORD,
    schema JSON NOT INDEXED,
    created DATE,
    updated DATE,
    published BOOLEAN,
    publishedTimestamp DATE,
    itemIndex KEYWORD,
    decoratedProperties JSON NOT INDEXED,
    idFieldName KEYWORD NOT INDEXED,
    versionFieldName KEYWORD NOT INDEXED,
    tenantIdFieldName KEYWORD NOT INDEXED,
    timeReferenceFieldName KEYWORD NOT INDEXED
);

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

-- Create the service_directory table if it does not exist
CREATE TABLE IF NOT EXISTS kinotic_service_directory (
    id KEYWORD,
    serviceAddress KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    projectId KEYWORD,
    namespace KEYWORD,
    name KEYWORD,
    version KEYWORD,
    zone KEYWORD,
    description TEXT,
    serviceDefinition JSON NOT INDEXED,
    advertised BOOLEAN,
    mcpExposed BOOLEAN,
    mcpTools OBJECT (
        name KEYWORD,
        title KEYWORD,
        description TEXT,
        inputSchema JSON NOT INDEXED,
        cri KEYWORD NOT INDEXED,
        annotations OBJECT (
            readOnlyHint BOOLEAN,
            destructiveHint BOOLEAN,
            idempotentHint BOOLEAN
        ) NOT INDEXED
    ),
    online BOOLEAN,
    lastStatusChange DATE,
    livenessVerifiedAt LONG,
    contractHash KEYWORD,
    authzTypes KEYWORD,
    authzParent KEYWORD,
    authzPermissions KEYWORD
);

-- Participant Identity: authenticated identities — a person of one scope (type=SYSTEM_USER for the
-- system console, ORGANIZATION_USER for organizations, APPLICATION_USER for one application), a client
-- acting on a person's behalf (type=DELEGATE), or a machine (type=MACHINE). Scope is encoded structurally
-- by which of organizationId / applicationId is set: organizationId only = ORGANIZATION, both set =
-- APPLICATION, both null = SYSTEM; an ORGANIZATION_USER carries its organizationId. A person in several
-- organizations is a separate ORGANIZATION_USER of each. A user's sign-in methods are its kinotic_identity_credential
-- and, for an organization's or an application's user, its kinotic_oidc_binding rows, and pending marks a user an
-- administrator added that has neither yet; a delegate
-- authenticates with the tokens its owner's authorization minted and a machine with its credential, so how
-- a row authenticates follows from its type.
-- Uniqueness rules (enforced in service layer): one SYSTEM_USER per email, one ORGANIZATION_USER per
-- (email, organizationId), one APPLICATION_USER per (email, organizationId, applicationId); one DELEGATE per (ownerId, clientKey,
-- organizationId, applicationId).
CREATE TABLE IF NOT EXISTS kinotic_participant_identity (
    id KEYWORD,
    type KEYWORD,
    email KEYWORD,
    displayName KEYWORD,
    ownerId KEYWORD,
    clientKey KEYWORD,
    delegateType KEYWORD,
    machineType KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    tenantId KEYWORD,
    enabled BOOLEAN,
    pending BOOLEAN,
    created DATE,
    updated DATE
);

-- IAM Credential: password hashes stored separately from user entities
CREATE TABLE IF NOT EXISTS kinotic_identity_credential (
    id KEYWORD,
    secretHash KEYWORD NOT INDEXED
);

-- OIDC Binding: a user's sign-in method through a provider — the sub claim asserted under one OIDC
-- configuration, bound to the user it signs in. id is <organizationId>/<oidcConfigId>:<subject> for an
-- organization's user and <organizationId>/<applicationId>/<oidcConfigId>:<subject> for an application's user,
-- so a callback reads the binding by a get and a provider identity signs in at most one user of each
-- organization and of each application. organizationId and applicationId are the bound user's scope,
-- applicationId null for an organization's user. A system user's binding is kept under the system's id,
-- 'system', which no organization holds: <system>/<oidcConfigId>:<subject>.
CREATE TABLE IF NOT EXISTS kinotic_oidc_binding (
    id KEYWORD,
    identityId KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    oidcConfigId KEYWORD,
    subject KEYWORD,
    created DATE
);

-- OIDC Configuration: every OIDC provider configuration (OidcConfiguration), discriminated by
-- type the way kinotic_participant_identity is. ORG_SIGNUP and APP_SOCIAL rows are the system's
-- managed registrations (ManagedOidcConfiguration): they belong to no organization, are seeded below,
-- and name their client secret in the system's secret storage with secretNameRef. type=ORG_SIGNUP
-- (GitHub) powers the "Continue with X" buttons on org signup and org login; type=APP_SOCIAL
-- (Google, Microsoft) is the registration an APPLICATION row of the same provider kind signs in through
-- when its clientRegistrationType is MANAGED. type=ORGANIZATION, type=APPLICATION and type=TENANT are providers an
-- organization configured for one of its own sign-in scopes (OwnedOidcConfiguration: organizationId set
-- and enforced by the service, applicationId set for APPLICATION and TENANT, tenantId for TENANT): the
-- organization's own login, that application's, or the login of that tenant of the application, which
-- also offers what the application's does. type=SYSTEM is a provider the deployment's operators configured for
-- the system console's login, an owned row like an organization's whose organizationId is the system's id,
-- 'system'. A configuration is offered at its own scope only; an organization wanting the same
-- provider at another scope copies it there (OidcConfigurationService.copy). createUserOnSignIn says
-- whether an identity the provider verifies that no user of the scope is bound to becomes a user on
-- first sign-in. An APPLICATION row's clientRegistrationType says whose registration with the provider
-- a sign-in uses: MANAGED, the system's APP_SOCIAL row of its provider kind, or OWN, the row's own
-- client; a MANAGED row keeps its own client fields for a switch back. The row names no client secret: OidcConfigurationService.save(configuration,
-- clientSecret) holds the secret in the organization's scope of the secret storage
-- (SecretStorageService), keyed by the row's id, and confidentialClient records that one is held. Nor
-- does it name a URL: it names the organization's account at the provider (providerAccount), and the
-- authority is derived from the provider kind's template on save. The endpoint overrides and scopes
-- are columns of the managed kinds only.
CREATE TABLE IF NOT EXISTS kinotic_oidc_configuration (
    id KEYWORD,
    type KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    tenantId KEYWORD,
    providerAccount KEYWORD NOT INDEXED,
    confidentialClient BOOLEAN,
    createUserOnSignIn BOOLEAN,
    clientRegistrationType KEYWORD,
    name KEYWORD,
    provider KEYWORD,
    clientId KEYWORD NOT INDEXED,
    secretNameRef KEYWORD NOT INDEXED,
    authority KEYWORD,
    authorizationUri KEYWORD NOT INDEXED,
    tokenUri KEYWORD NOT INDEXED,
    userInfoUri KEYWORD NOT INDEXED,
    userEmailsUri KEYWORD NOT INDEXED,
    scopes KEYWORD NOT INDEXED,
    audience KEYWORD NOT INDEXED,
    enabled BOOLEAN,
    created DATE,
    updated DATE
);

-- Sign-in with an email and a password at one sign-in scope of an organization (PasswordConfiguration):
-- its own login, one of its applications', or one tenant's of an application. A scope has at most one,
-- whose id derives from the scope: <organizationId>[:<applicationId>[:<tenantId>]]. The system console's
-- login has one too, under the system's id, 'system', seeded below.
CREATE TABLE IF NOT EXISTS kinotic_password_configuration (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    tenantId KEYWORD,
    enabled BOOLEAN,
    createUserOnSignIn BOOLEAN,
    created DATE,
    updated DATE
);

-- The system console's login takes an email and a password from the start, so the first system user signs in
-- before any provider is configured; the deployment's operators turn it off once their own provider signs them in.
INSERT INTO kinotic_password_configuration (id, organizationId, enabled, createUserOnSignIn, created, updated) VALUES ('system', 'system', true, false, '2026-11-17', '2026-11-17') WITH REFRESH, ROUTING 'system', DOCUMENT_ID 'system--system';

-- LLM configuration: a large language model the system's services call, which system users
-- manage in the system console (LlmConfigurationService) and a service selects by its unique name.
-- The row names no API key: LlmConfigurationService.save(configuration, apiKey) holds the key in the
-- system's scope of the secret storage, keyed by the row's id, and apiKeyHeld records that one is held.
CREATE TABLE IF NOT EXISTS kinotic_llm_configuration (
    id KEYWORD,
    name KEYWORD,
    provider KEYWORD,
    model KEYWORD NOT INDEXED,
    endpoint KEYWORD NOT INDEXED,
    maxTokens INTEGER NOT INDEXED,
    temperature DOUBLE NOT INDEXED,
    apiKeyHeld BOOLEAN,
    created DATE,
    updated DATE
);

-- Installed license key: the one Kinotic Enterprise License key the whole cluster runs on (EntitlementService),
-- under the id 'installed', which a system user installs on the system console's License page.
CREATE TABLE IF NOT EXISTS kinotic_installed_license_key (
    id KEYWORD,
    licenseKey KEYWORD NOT INDEXED,
    installed DATE
);

-- Organization: orgs developing applications on the platform.
CREATE TABLE IF NOT EXISTS kinotic_organization (
    id KEYWORD,
    name KEYWORD,
    description TEXT,
    createdBy KEYWORD,
    created DATE,
    updated DATE
);

-- Pending sign-ups (email-verification or OIDC) awaiting completion (PendingSignUp): the identity
-- to create plus authType, the sign-in method it chose. The organization name is collected at
-- completion, not stored here.
CREATE TABLE IF NOT EXISTS kinotic_pending_signup (
    id KEYWORD,
    verificationToken KEYWORD,
    expiresAt DATE,
    claimedUntil LONG,
    created DATE,
    email KEYWORD,
    displayName KEYWORD,
    authType KEYWORD,
    oidcSubject KEYWORD,
    oidcConfigId KEYWORD
);

-- Pending application sign-ups (PendingApplicationSignUp): a person signing up to an application with an
-- email and a password, from the verification email until the person follows its link and chooses a
-- password. Single-use: consumed and deleted when completed, or found expired.
CREATE TABLE IF NOT EXISTS kinotic_pending_application_sign_up (
    id KEYWORD,
    verificationToken KEYWORD,
    expiresAt DATE,
    claimedUntil LONG,
    created DATE,
    email KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD
);

-- Pending member invitations (PendingInvite) awaiting acceptance: the invitee's identity, the
-- scope they join (organizationId always set; applicationId only for app-member invites, with the
-- application's tenantId when the invitee joins one), and
-- inviter attribution for the email/accept page. No sign-in method: the invitee chooses password
-- or OIDC at accept. Single-use: consumed and deleted when accepted, cancelled, or found expired.
CREATE TABLE IF NOT EXISTS kinotic_pending_invite (
    id KEYWORD,
    verificationToken KEYWORD,
    expiresAt DATE,
    claimedUntil LONG,
    created DATE,
    email KEYWORD,
    displayName KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    tenantId KEYWORD,
    invitedById KEYWORD,
    invitedByName KEYWORD
);

-- An application's customized invitation email (InviteEmailTemplate): Handlebars sources
-- replacing the built-in invitation template, at most one row per application.
CREATE TABLE IF NOT EXISTS kinotic_invite_email_template (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    subject TEXT,
    htmlBody TEXT,
    textBody TEXT,
    created DATE,
    updated DATE
);

-- OAuth 2.0 Device Authorization Grant (RFC 8628): pending CLI device-code login flows.
-- Short-lived (minutes); deleted once the CLI collects its tokens. deviceCodeHash is the
-- SHA-256 of the high-entropy device_code the CLI polls with — the plaintext is never stored.
-- issuer is the OAuth issuer of the server that started the flow, the only one that redeems it.
CREATE TABLE IF NOT EXISTS kinotic_device_code_grant (
    id KEYWORD,
    issuer KEYWORD,
    deviceCodeHash KEYWORD,
    userCode KEYWORD,
    identityId KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    deviceName KEYWORD NOT INDEXED,
    created DATE,
    expiresAt DATE,
    lastPolledAt DATE,
    intervalSeconds INTEGER
);

-- Rotating refresh tokens for CLI sessions. tokenHash is the SHA-256 of the refresh token —
-- the plaintext lives only on the client. familyId groups a rotation lineage so presenting
-- an already-rotated token (reuse) can revoke the whole family.
-- audience is the surface access tokens minted from a lineage are valid for; rotation
-- preserves it, so an MCP host's lineage can never mint a published-services token or the
-- reverse. Each token is routed by its identityId, so an identity's tokens share one shard and a
-- revocation reads them all at one point in time.
CREATE TABLE IF NOT EXISTS kinotic_refresh_token (
    id KEYWORD,
    tokenHash KEYWORD,
    identityId KEYWORD,
    familyId KEYWORD,
    label KEYWORD NOT INDEXED,
    audience KEYWORD,
    created DATE,
    expiresAt DATE,
    lastUsedAt DATE,
    revoked BOOLEAN,
    replacedById KEYWORD NOT INDEXED
);

-- OAuth 2.1 authorization server (PKCE authorization-code grant) that MCP hosts drive to reach
-- POST /mcp. Clients are not stored: a client_id is a Client ID Metadata Document URL the
-- authorization server fetches and validates per request
-- (draft-ietf-oauth-client-id-metadata-document).
--
-- Authorization-code flows in progress: created by the authorize endpoint, bound to a user when
-- the consent page approves, and deleted when the code is exchanged. codeHash is the SHA-256 of
-- the authorization code — the plaintext is never stored. issuer is the OAuth issuer of the server
-- whose authorize endpoint began the flow, the only one that exchanges its code.
CREATE TABLE IF NOT EXISTS kinotic_oauth_authorization_grant (
    id KEYWORD,
    issuer KEYWORD,
    clientId KEYWORD,
    clientName KEYWORD NOT INDEXED,
    redirectUri KEYWORD NOT INDEXED,
    codeChallenge KEYWORD NOT INDEXED,
    scope KEYWORD NOT INDEXED,
    resource KEYWORD NOT INDEXED,
    state KEYWORD NOT INDEXED,
    identityId KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    codeHash KEYWORD,
    created DATE,
    expiresAt DATE
);

-- The vm-manager nodes. state.desired is taking workloads; state.observed is taking workloads or
-- draining, with NODE_UNREACHABLE set by silence or an undelivered call; healthMessage keeps the
-- reason a node gives for not taking workloads. The free* columns are the totals less what the
-- runs still open on the node are sized for, taken and returned in one shard operation each.
CREATE TABLE IF NOT EXISTS kinotic_vm_node (
    id KEYWORD,
    name KEYWORD,
    hostname KEYWORD,
    state OBJECT (conditions OBJECT (type KEYWORD, message TEXT, since DATE), parent KEYWORD, dirty BOOLEAN, dirtyAt LONG, unrecorded JSON NOT INDEXED, desired OBJECT (phase KEYWORD), observed OBJECT (phase KEYWORD), generation LONG, observedGeneration LONG, desiredAt LONG, deletionRequested DATE, reconciled BOOLEAN),
    healthMessage TEXT,
    providerType KEYWORD,
    totalCpus INTEGER,
    totalMemoryMb INTEGER,
    totalDiskMb INTEGER,
    freeCpus DOUBLE,
    freeMemoryMb INTEGER,
    freeDiskMb INTEGER,
    lastSeen DATE,
    workloadDataDir KEYWORD
);

-- Create the workload table for tracking deployed workloads.
-- organizationId/applicationId encode who the workload runs on behalf of (both null = system
-- workload); the mapping is strict, so every Workload entity field must be declared here. A
-- workload keeps the last status its node reported and carries NODE_UNREACHABLE in its state
-- until the node's next report clears it.
CREATE TABLE IF NOT EXISTS kinotic_workload (
    id KEYWORD,
    name KEYWORD,
    description TEXT,
    nodeId KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    image KEYWORD,
    cpus DOUBLE,
    memoryMb INTEGER,
    diskSizeMb INTEGER,
    network OBJECT (mode KEYWORD, allowedHosts KEYWORD),
    logPolicy OBJECT (maxSizeMb INTEGER, maxFiles INTEGER),
    telemetry BOOLEAN,
    detached BOOLEAN,
    status KEYWORD,
    exitCode INTEGER,
    state OBJECT (conditions OBJECT (type KEYWORD, message TEXT, since DATE), parent KEYWORD, dirty BOOLEAN, dirtyAt LONG, unrecorded JSON NOT INDEXED),
    environment JSON NOT INDEXED,
    secrets JSON NOT INDEXED,
    portMappings OBJECT (hostPort INTEGER, guestPort INTEGER, protocol KEYWORD, hostIp KEYWORD),
    volumeMounts OBJECT (hostPath KEYWORD, guestPath KEYWORD, readOnly BOOLEAN, sizeLimitMb INTEGER),
    entrypoint KEYWORD NOT INDEXED,
    cmd KEYWORD NOT INDEXED,
    created DATE,
    updated DATE
);

-- Create the job_run table for the persistent history of grind job executions. A run whose node
-- leaves the cluster is ended FAILED by the cluster membership watch, with SERVER_NODE_LEFT in its
-- state. A run carries the deployment it was made by as its parent.
CREATE TABLE IF NOT EXISTS kinotic_job_run (
    id KEYWORD,
    name KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    projectId KEYWORD,
    version KEYWORD,
    description TEXT,
    status KEYWORD,
    error TEXT,
    resumedFrom KEYWORD,
    nodeId KEYWORD,
    started DATE,
    finished DATE,
    state OBJECT (conditions OBJECT (type KEYWORD, message TEXT, since DATE), parent KEYWORD, dirty BOOLEAN, dirtyAt LONG, unrecorded JSON NOT INDEXED)
);

-- Create the task_record table for the per-task history of a job run
CREATE TABLE IF NOT EXISTS kinotic_task_record (
    id KEYWORD,
    jobRunId KEYWORD,
    taskPath KEYWORD,
    description TEXT,
    icon KEYWORD,
    status KEYWORD,
    storeType KEYWORD,
    dynamicTasks BOOLEAN,
    storedName KEYWORD,
    stateValueType KEYWORD,
    stateValue JSON NOT INDEXED,
    wireValue JSON NOT INDEXED,
    view JSON NOT INDEXED,
    error TEXT,
    started DATE,
    finished DATE
);

-- The ledger: one entry per write to a watched record, saying what happened, from where and why.
-- The record says what it is now; its entries say how it got there. @timestamp is the write's time,
-- name the record's name as the write left it, so an entry stays readable once the record is gone.
CREATE DATA STREAM kinotic_watch_event (type KEYWORD, id KEYWORD, name KEYWORD, scope KEYWORD, parent KEYWORD, eventType KEYWORD, source KEYWORD, serverNodeId KEYWORD, generation LONG, message TEXT, value JSON NOT INDEXED) WITH (DATA_RETENTION = '30d') ;

-- The system's managed IdP registrations: github-platform (ORG_SIGNUP) powers the "Continue with
-- GitHub" button on org signup and login; google-platform and entra-platform (APP_SOCIAL) are the
-- social sign-in an organization may offer to its application's users.
--
-- The OAuth client secret for each row is resolved at OAuth2-build time via
-- SecretReferenceResolver — Azure Key Vault in prod (kinotic.domain.secretStorage.azure.vaultUrl)
-- or KINOTIC_AKV_<uppercased,sanitized-secretNameRef> properties in dev. The secret name
-- here must match the AKV secret object name terraform creates. Only the managed kinds carry a
-- secretNameRef; an ORGANIZATION row has none and cannot name a system secret.
--
-- audience is intentionally not set: for these social providers (Google, Microsoft Entra
-- /common) the OAuth2 code-for-token exchange already pins the resulting id_token to our
-- client_id, and the signature is verified against the IdP's JWKS. Validating aud against
-- a configured value would only be belt-and-suspenders here. Per-org ORGANIZATION
-- rows used for SSO can populate audience when the org admin uses a custom audience
-- identifier — the orchestrator + Vert.x validation kicks in automatically when the field
-- is non-blank.
--
-- Rows for OIDC-compliant providers (Google, Entra) need only authority — endpoints come
-- from the provider's discovery document and identity from the id_token. Providers without
-- OIDC support (GitHub) set everything explicitly: authorizationUri/tokenUri for the code
-- flow, userInfoUri for identity, userEmailsUri for a GitHub-style verified-email lookup,
-- and scopes as the space-delimited OAuth scope string.
--
-- Each IdP application registration must list its redirect URI, per environment origin: one per
-- registration, which every flow through it (a login, a sign-up, an invitation, connecting a sign-in
-- method) returns to, the flow's purpose riding on the session.
-- An ORG_SIGNUP registration:
--   <managementApiBaseUrl>/api/auth/org/login/social/callback/<id>
-- An APP_SOCIAL registration (the app server's apex host answers the callback for every application):
--   <appServerApiBaseUrl>/api/auth/app/login/social/callback/<id>

INSERT INTO kinotic_oidc_configuration (id, type, name, provider, clientId, secretNameRef, authority, enabled, created, updated) VALUES ('entra-platform', 'APP_SOCIAL', 'Microsoft', 'azure-ad', 'f24706cc-55ff-4d17-b72c-11ddfa87966a', 'entra-platform', 'https://login.microsoftonline.com/common/v2.0', true, '2026-05-05', '2026-05-05') WITH REFRESH;

INSERT INTO kinotic_oidc_configuration (id, type, name, provider, clientId, secretNameRef, authority, enabled, created, updated) VALUES ('google-platform', 'APP_SOCIAL', 'Google', 'google', '1018531658131-komame5nk0m59fkp4836b4hrci0r538r.apps.googleusercontent.com', 'google-platform', 'https://accounts.google.com', true, '2026-05-05', '2026-05-05') WITH REFRESH;

-- github-platform must be the kinotic-ai GitHub App's own OAuth credential — it signs
-- users in AND verifies installation ownership at link time (see the Defense in Depth
-- doc). Required App settings: a client secret (AKV name = secretNameRef); "Request
-- user authorization (OAuth) during installation" checked; callback URLs under
-- "Identifying and authorizing users" = <managementApiBaseUrl>/api/github/install/callback FIRST
-- (install redirects go to the first callback URL) plus the ORG_SIGNUP URL above; the
-- "Email addresses: read-only" account permission. Scopes are inert for GitHub Apps.

INSERT INTO kinotic_oidc_configuration (id, type, name, provider, clientId, secretNameRef, authority, authorizationUri, tokenUri, userInfoUri, userEmailsUri, scopes, enabled, created, updated) VALUES ('github-platform', 'ORG_SIGNUP', 'GitHub', 'github', 'Iv23liN1suytxICfhtOz', 'github-platform', 'https://github.com/login', 'https://github.com/login/oauth/authorize', 'https://github.com/login/oauth/access_token', 'https://api.github.com/user', 'https://api.github.com/user/emails', 'read:user user:email', true, '2026-08-01', '2026-08-01') WITH REFRESH;
