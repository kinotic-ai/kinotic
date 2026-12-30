-- Each tool call of a recorded turn of a builder conversation that failed, with whether a later call of the same
-- tool in the turn worked.
ALTER TABLE kinotic_use_conversation_review ADD COLUMN turns OBJECT (failures OBJECT (tool KEYWORD, title KEYWORD, error TEXT, recovered BOOLEAN));

-- Everything Kin said and did in each recorded turn of a builder conversation, in full: the words of each answer of
-- the model and each tool call with all of its arguments and its answer (id is <conversationId>:<turn>). The turn's
-- start is the stream's @timestamp; about the last thirty days are kept.
CREATE DATA STREAM kinotic_use_turn_transcript (
    id KEYWORD,
    organizationId KEYWORD,
    applicationId KEYWORD,
    conversationId KEYWORD,
    turn INTEGER,
    entries OBJECT (
        type KEYWORD,
        started DATE,
        text TEXT,
        tool KEYWORD,
        title KEYWORD,
        input TEXT,
        result TEXT,
        durationMs LONG,
        failed BOOLEAN
    ) NOT INDEXED
) WITH (DATA_RETENTION = '30d') ;
