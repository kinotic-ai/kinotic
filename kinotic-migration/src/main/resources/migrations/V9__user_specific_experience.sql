-- Whether an application offers its users the User Specific Experience.
ALTER TABLE kinotic_application ADD COLUMN userExperienceEnabled BOOLEAN;

-- The conversations an application's users hold with the Kinotic assistant of the User Specific Experience, each
-- read and continued only by the user who started it (ownerId).
CREATE TABLE IF NOT EXISTS kinotic_experience_conversation (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    ownerId KEYWORD,
    title TEXT,
    messages OBJECT (role KEYWORD, text TEXT),
    created DATE,
    updated DATE
);

-- The views an application's users had the assistant of the User Specific Experience write for them, each seen
-- and changed only by the user who owns it (ownerId): the source of the latest version, and the bundle built from it.
CREATE TABLE IF NOT EXISTS kinotic_experience_view (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    ownerId KEYWORD,
    name TEXT,
    description TEXT,
    pinned BOOLEAN,
    source KEYWORD NOT INDEXED,
    url KEYWORD,
    lastJobRunId KEYWORD,
    failure TEXT,
    state OBJECT (conditions OBJECT (type KEYWORD, message TEXT, since DATE), parent KEYWORD, dirty BOOLEAN, dirtyAt LONG, unrecorded JSON NOT INDEXED, desired OBJECT (phase KEYWORD, version LONG), observed OBJECT (phase KEYWORD, version LONG), generation LONG, observedGeneration LONG, desiredAt LONG, deletionRequested DATE, reconciled BOOLEAN),
    created DATE,
    updated DATE
);

-- The most recent saved versions of each view, kept so its owner can go back to an earlier one. The id is the view's id.
CREATE TABLE IF NOT EXISTS kinotic_experience_view_history (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    versions OBJECT (version LONG, name TEXT, description TEXT, source KEYWORD NOT INDEXED, created DATE)
);

-- What an application's users asked the assistant of the User Specific Experience to remember, each read and
-- removed only by the user who stated it (ownerId).
CREATE TABLE IF NOT EXISTS kinotic_experience_preference (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    ownerId KEYWORD,
    text TEXT,
    created DATE
);
