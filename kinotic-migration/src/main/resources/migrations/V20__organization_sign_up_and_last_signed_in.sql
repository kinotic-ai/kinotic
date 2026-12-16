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
