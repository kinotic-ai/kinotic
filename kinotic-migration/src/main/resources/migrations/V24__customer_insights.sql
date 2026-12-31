-- Where and how each organization's founder signed up (OrganizationSignUp), keyed by the organization's id and
-- recorded while the system's kinotic.cloud feature flag is on, for the system's customer insights.
CREATE TABLE IF NOT EXISTS kinotic_organization_sign_up (
    id KEYWORD,
    created DATE,
    country KEYWORD,
    region KEYWORD,
    deviceType KEYWORD,
    utmTags OBJECT (source KEYWORD, medium KEYWORD, campaign KEYWORD, content KEYWORD, term KEYWORD),
    metaAdClick OBJECT (clickId KEYWORD NOT INDEXED, campaignId KEYWORD, adSetId KEYWORD, adId KEYWORD)
);

-- When each user last signed in through a browser.
ALTER TABLE kinotic_participant_identity ADD COLUMN lastSignedIn DATE;

-- The latest daily rollup of each organization's activity (OrganizationActivity), keyed by the organization's id,
-- for the system's customer insights.
CREATE TABLE IF NOT EXISTS kinotic_organization_activity (
    id KEYWORD,
    organizationName KEYWORD,
    created DATE,
    founderEmail KEYWORD,
    founderName KEYWORD,
    country KEYWORD,
    region KEYWORD,
    deviceType KEYWORD,
    utmTags OBJECT (source KEYWORD, medium KEYWORD, campaign KEYWORD, content KEYWORD, term KEYWORD),
    metaAdClick OBJECT (clickId KEYWORD NOT INDEXED, campaignId KEYWORD, adSetId KEYWORD, adId KEYWORD),
    applicationCount LONG,
    projectCount LONG,
    entityDefinitionCount LONG,
    memberCount LONG,
    applicationUserCount LONG,
    memberCallsLast7Days LONG,
    memberCallsLast30Days LONG,
    applicationUserCallsLast7Days LONG,
    applicationUserCallsLast30Days LONG,
    llmCallsLast7Days LONG,
    llmCallsLast30Days LONG,
    builderTurnsLast7Days LONG,
    builderTurnsLast30Days LONG,
    flaggedBuilderTurnsLast7Days LONG,
    flaggedBuilderTurnsLast30Days LONG,
    builderTokensLast7Days LONG,
    builderTokensLast30Days LONG,
    buildSpendThisWeekMicroDollars LONG,
    firstBuiltWithKin DATE,
    llmConnectionCount LONG,
    llmFirstConnected DATE,
    lastSignedIn DATE,
    active BOOLEAN,
    firstApplicationCreated DATE,
    firstDeployed DATE,
    firstApplicationUserCreated DATE,
    rolledUp DATE
);

-- Each organization's activity on each day the rollup ran (OrganizationActivitySnapshot), entered under
-- <organizationId>:<yyyy-MM-dd>, so the system's customer insights can follow activity over time. The day is the
-- stream's @timestamp; about the last two years are kept.
CREATE DATA STREAM kinotic_organization_activity_snapshot (
    id KEYWORD,
    organizationId KEYWORD,
    active BOOLEAN,
    applicationCount LONG,
    memberCount LONG,
    applicationUserCount LONG,
    llmConnectionCount LONG,
    memberCallsLast7Days LONG,
    applicationUserCallsLast7Days LONG,
    llmCallsLast7Days LONG,
    builderTurnsLast7Days LONG,
    flaggedBuilderTurnsLast7Days LONG
) WITH (DATA_RETENTION = '730d') ;
