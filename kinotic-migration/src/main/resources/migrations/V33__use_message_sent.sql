-- When each message of a conversation was sent, so a reviewer reads when every exchange happened.
ALTER TABLE kinotic_use_conversation ADD COLUMN messages OBJECT (sent DATE);
