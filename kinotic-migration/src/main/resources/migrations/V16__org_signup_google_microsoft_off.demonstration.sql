-- A demonstration server holds the secrets of none of the system's IdP registrations, so these two are off as the others are.
UPDATE kinotic_oidc_configuration SET enabled = false WHERE id = 'google-signup' WITH REFRESH ;
UPDATE kinotic_oidc_configuration SET enabled = false WHERE id = 'entra-signup' WITH REFRESH ;
