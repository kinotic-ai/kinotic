-- What needs a member's attention in each organization, one row per problem while it lasts; the rows
-- of an organization are its inbox. type says what the row reports: a VULNERABILITY is an advisory
-- affecting a project's SBOM, held in finding, with <projectId>~<advisoryId> as its id; every other
-- type has <type>~<subjectId> as its id and says what went wrong in reason.
CREATE TABLE IF NOT EXISTS kinotic_alert (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    projectId KEYWORD,
    type KEYWORD,
    subjectId KEYWORD,
    reason TEXT,
    finding OBJECT (
        advisoryId KEYWORD,
        aliases KEYWORD,
        summary TEXT,
        type KEYWORD,
        severity KEYWORD,
        packages JSON NOT INDEXED
    ),
    placementRequest OBJECT (
        cpus DOUBLE NOT INDEXED,
        memoryMb INTEGER NOT INDEXED,
        diskMb INTEGER NOT INDEXED
    ),
    created DATE,
    acknowledged BOOLEAN
);

-- What needs a system user's attention, one row per problem while it lasts, shaped as kinotic_alert
-- is and naming no organization.
CREATE TABLE IF NOT EXISTS kinotic_system_alert (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    projectId KEYWORD,
    type KEYWORD,
    subjectId KEYWORD,
    reason TEXT,
    finding OBJECT (
        advisoryId KEYWORD,
        aliases KEYWORD,
        summary TEXT,
        type KEYWORD,
        severity KEYWORD,
        packages JSON NOT INDEXED
    ),
    placementRequest OBJECT (
        cpus DOUBLE NOT INDEXED,
        memoryMb INTEGER NOT INDEXED,
        diskMb INTEGER NOT INDEXED
    ),
    created DATE,
    acknowledged BOOLEAN
);

-- The vulnerability alerts kinotic_vulnerability_alert holds become alerts of type VULNERABILITY,
-- each under the document id and routing it has, and leave the table they came from.
REINDEX kinotic_vulnerability_alert INTO kinotic_alert WITH (
    SCRIPT = 'ctx._source.type = "VULNERABILITY"',
    WAIT = TRUE
);
DELETE FROM kinotic_vulnerability_alert WHERE acknowledged = true;
DELETE FROM kinotic_vulnerability_alert WHERE acknowledged = false;
