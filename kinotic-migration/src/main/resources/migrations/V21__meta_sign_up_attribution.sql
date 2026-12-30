-- What a sign-up reported to Meta's Conversions API as a Lead told Meta about the visitor, one row per
-- organization with the organization's id as its id, kept until the organization's first deployment is
-- reported as a CompleteRegistration with the same values.
CREATE TABLE IF NOT EXISTS kinotic_meta_sign_up_attribution (
    id KEYWORD,
    fbc KEYWORD NOT INDEXED,
    fbp KEYWORD NOT INDEXED,
    clientIp KEYWORD NOT INDEXED,
    userAgent KEYWORD NOT INDEXED,
    limitedDataUse BOOLEAN NOT INDEXED,
    created DATE
);
