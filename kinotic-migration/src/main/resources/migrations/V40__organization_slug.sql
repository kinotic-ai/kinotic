-- The slug of each organization's name. Every organization so far has the slug of its name as its id.
ALTER TABLE kinotic_organization ADD COLUMN slug KEYWORD;
UPDATE kinotic_organization SET slug = id + '' WHERE id != '' WITH REFRESH;

-- The claim of each organization on the slug of its name, under the slug as its document id, so that no two
-- organizations hold one. Every organization so far claims its slug under its id.
CREATE TABLE IF NOT EXISTS kinotic_organization_slug (
    organizationId KEYWORD,
    created DATE
);
REINDEX kinotic_organization INTO kinotic_organization_slug WITH (
    SOURCE_FIELDS = 'id,created',
    SCRIPT = 'ctx._source.organizationId = ctx._source.remove("id")',
    WAIT = TRUE
);
