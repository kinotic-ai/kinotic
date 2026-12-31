-- How many commits Kin made in a recorded turn of a builder conversation. A turn recorded before this has no count.
ALTER TABLE kinotic_use_conversation_review ADD COLUMN turns OBJECT (commits INTEGER);
