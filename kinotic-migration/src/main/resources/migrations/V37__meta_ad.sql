-- What each Meta ad that brought a founder to Kinotic is called (MetaAd), keyed by Meta's id of the ad, for the
-- system's customer insights.
CREATE TABLE IF NOT EXISTS kinotic_meta_ad (
    id KEYWORD,
    name KEYWORD,
    adSetName KEYWORD,
    campaignId KEYWORD,
    campaignName KEYWORD
);
