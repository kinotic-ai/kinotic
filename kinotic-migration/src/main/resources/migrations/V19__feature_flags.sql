-- The feature flags of the system, the organizations, their applications and their applications' tenants
-- (FeatureFlagService): a check of a flag reads the most specific flag of its name for the checking scope, the
-- tenant's, else the application's, else the organization's, else the system's. The system's flags are kept under
-- organizationId 'system'.
CREATE TABLE IF NOT EXISTS kinotic_feature_flag (
    id KEYWORD,
    name KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    tenantId KEYWORD,
    enabled BOOLEAN,
    description TEXT,
    created DATE,
    updated DATE
);
