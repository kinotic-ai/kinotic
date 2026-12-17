-- How many messages each user (id) has sent Kin, the assistant of the User Specific Experience, in an
-- organization on one day, which the installation's daily message limit is held against.
CREATE TABLE IF NOT EXISTS kinotic_use_message_count (
    id KEYWORD,
    organizationId KEYWORD,
    day KEYWORD,
    messages INTEGER
);
