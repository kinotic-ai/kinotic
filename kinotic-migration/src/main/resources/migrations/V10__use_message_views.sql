-- The views the assistant showed in a reply, so a conversation opened again shows them where they were.
ALTER TABLE kinotic_use_conversation ADD COLUMN messages OBJECT (viewIds KEYWORD);
