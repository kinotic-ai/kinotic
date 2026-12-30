-- What each recorded turn of a builder conversation cost, in millionths of a dollar.
ALTER TABLE kinotic_use_conversation_review ADD COLUMN turns OBJECT (costMicroDollars LONG);
