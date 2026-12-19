-- The issues Kin reported in a recorded turn of a builder conversation: what the user asked for that Kinotic cannot do,
-- and what the user said is wrong with what Kin built.
ALTER TABLE kinotic_use_conversation_review ADD COLUMN turns OBJECT (reportedIssues OBJECT (flag KEYWORD, subject KEYWORD, detail TEXT));
