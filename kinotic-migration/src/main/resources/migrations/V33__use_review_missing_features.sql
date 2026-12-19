-- What a user asked for in a recorded turn of a builder conversation that Kinotic cannot do, each named as Kin
-- reported it.
ALTER TABLE kinotic_use_conversation_review ADD COLUMN turns OBJECT (missingFeatures KEYWORD);
