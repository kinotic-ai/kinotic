-- kinotic_use_review_read held who opened a builder conversation, which is no longer recorded. No row has an
-- empty id, so this removes them all.
DELETE FROM kinotic_use_review_read WHERE id != '';
