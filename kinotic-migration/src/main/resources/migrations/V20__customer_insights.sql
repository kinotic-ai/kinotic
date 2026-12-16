-- Where and how each organization's founder signed up (OrganizationSignUp), keyed by the organization's id and
-- recorded while the system's kinotic.cloud feature flag is on, for the system's customer insights.
CREATE TABLE IF NOT EXISTS kinotic_organization_sign_up (
    id KEYWORD,
    founderId KEYWORD,
    created DATE,
    country KEYWORD,
    region KEYWORD,
    deviceType KEYWORD
);

-- When each user last signed in through a browser.
ALTER TABLE kinotic_participant_identity ADD COLUMN lastSignedIn DATE;

-- The latest daily rollup of each organization's activity (OrganizationActivity), keyed by the organization's id,
-- for the system's customer insights.
CREATE TABLE IF NOT EXISTS kinotic_organization_activity (
    id KEYWORD,
    organizationName KEYWORD,
    created DATE,
    country KEYWORD,
    region KEYWORD,
    deviceType KEYWORD,
    applicationCount LONG,
    projectCount LONG,
    memberCount LONG,
    applicationUserCount LONG,
    llmConnectionCount LONG,
    llmFirstConnected DATE,
    lastSignedIn DATE,
    deploysLast7Days LONG,
    deploysLast30Days LONG,
    rolledUp DATE
);
