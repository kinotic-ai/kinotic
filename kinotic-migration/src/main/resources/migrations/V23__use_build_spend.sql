-- What the builds of Kin, the assistant of the User Specific Experience, cost in one week, which the
-- installation's weekly build budget is held against: one spend per organization (id is the organization's), and
-- one for all organizations together (id is the system's).
CREATE TABLE IF NOT EXISTS kinotic_use_build_spend (
    id KEYWORD,
    organizationId KEYWORD,
    week KEYWORD,
    microDollars LONG
);
