-- The slug of each organization's name, claimed by the organization whose name it is, so that no two organizations
-- share one. An organization whose id is the slug of its name holds no claim: its id holds the slug.
CREATE TABLE IF NOT EXISTS kinotic_organization_slug (
    id KEYWORD,
    organizationId KEYWORD,
    created DATE
);
