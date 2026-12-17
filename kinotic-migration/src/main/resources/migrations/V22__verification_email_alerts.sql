-- The verification email a pending email/password sign-up is sent in place of Kinotic's, kept so the email can
-- be sent again the same way.
ALTER TABLE kinotic_pending_signup ADD COLUMN emailTemplate JSON NOT INDEXED;

-- The email of a VERIFICATION_EMAIL_FAILED alert, the address the verification email could not be sent to.
ALTER TABLE kinotic_system_alert ADD COLUMN email KEYWORD NOT INDEXED;
