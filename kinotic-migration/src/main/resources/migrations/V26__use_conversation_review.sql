-- When each tool call of a reply started, how long it took and whether it failed.
ALTER TABLE kinotic_use_conversation ADD COLUMN messages OBJECT (steps OBJECT (started DATE, durationMs LONG, failed BOOLEAN));

-- What the system's reviewers read about a conversation in which an application is built with Kin: a record of each
-- of its turns (id is the conversation's). What was said stays in kinotic_use_conversation.
CREATE TABLE IF NOT EXISTS kinotic_use_conversation_review (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    ownerId KEYWORD,
    title TEXT,
    flags KEYWORD,
    turns OBJECT (
        started DATE,
        ended DATE,
        messageIndex INTEGER,
        replyIndex INTEGER,
        outcome KEYWORD,
        flags KEYWORD,
        traceId KEYWORD,
        model KEYWORD,
        llmConfiguration KEYWORD,
        promptHash KEYWORD,
        skillsVersion KEYWORD,
        toolCalls INTEGER,
        inputTokens LONG,
        cacheReadTokens LONG,
        cacheWriteTokens LONG,
        outputTokens LONG,
        modelCalls OBJECT (
            started DATE,
            durationMs LONG,
            finishReason KEYWORD,
            cutOff BOOLEAN,
            inputTokens LONG,
            cacheReadTokens LONG,
            cacheWriteTokens LONG,
            outputTokens LONG
        )
    ),
    created DATE,
    updated DATE
);

-- Each time a system user opened an organization's conversation to review it.
CREATE TABLE IF NOT EXISTS kinotic_use_review_read (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    conversationId KEYWORD,
    readerId KEYWORD,
    read DATE
);
