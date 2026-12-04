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
