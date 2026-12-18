-- The tool calls the assistant made in a reply and how the reply's turn ended, so a later turn of the conversation
-- knows what was done.
ALTER TABLE kinotic_use_conversation ADD COLUMN messages OBJECT (steps OBJECT (tool KEYWORD, input TEXT, result TEXT), outcome KEYWORD);
-- The action a reply waits on the user's decision for, so the reply carries on from it whenever they decide.
ALTER TABLE kinotic_use_conversation ADD COLUMN messages OBJECT (approval OBJECT (id KEYWORD, tool KEYWORD, title TEXT, arguments TEXT, destructive BOOLEAN));
