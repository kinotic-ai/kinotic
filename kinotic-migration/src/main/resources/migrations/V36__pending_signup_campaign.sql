-- The campaign and ad an email sign-up was started from, kept until its emailed link is followed
ALTER TABLE kinotic_pending_signup ADD COLUMN utmTags OBJECT (source KEYWORD, medium KEYWORD, campaign KEYWORD, content KEYWORD, term KEYWORD);
ALTER TABLE kinotic_pending_signup ADD COLUMN metaAdClick OBJECT (clickId KEYWORD NOT INDEXED, campaignId KEYWORD, adSetId KEYWORD, adId KEYWORD);
