-- The action a reply waits on the user's decision for, so the reply carries on from it whenever they decide.
ALTER TABLE kinotic_use_conversation ADD COLUMN messages OBJECT (approval OBJECT (id KEYWORD, tool KEYWORD, title TEXT, arguments TEXT, destructive BOOLEAN));
