-- What each chat turn of the User Specific Experience used of the model that answered it: one row for each
-- message a user (ownerId) sent Kin, which the daily message limit counts.
CREATE TABLE IF NOT EXISTS kinotic_use_turn_usage (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    ownerId KEYWORD,
    conversationId KEYWORD,
    model KEYWORD,
    inputTokens LONG,
    outputTokens LONG,
    cacheReadTokens LONG,
    cacheWriteTokens LONG,
    started DATE
);
