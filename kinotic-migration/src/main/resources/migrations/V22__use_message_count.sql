-- How many messages Kin, the assistant of the User Specific Experience, was sent on one day, which the
-- installation's daily message limits are held against: one count per member of an organization (id is the
-- member's), and one per organization for the users of its applications (id is the organization's).
CREATE TABLE IF NOT EXISTS kinotic_use_message_count (
    id KEYWORD,
    organizationId KEYWORD,
    day KEYWORD,
    messages INTEGER
);
