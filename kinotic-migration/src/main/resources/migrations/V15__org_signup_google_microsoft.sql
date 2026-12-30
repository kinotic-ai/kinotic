-- Organizations sign up and in with Google and Microsoft as well as GitHub: one that signs up without
-- GitHub has its projects' repositories hosted by the system's Gitea. The two registrations are the
-- OAuth clients of google-platform and entra-platform, so each names that row's client id and secret;
-- the client must also list this row's redirect URI, per environment origin:
--   <managementApiBaseUrl>/api/auth/org/login/social/callback/<id>
INSERT INTO kinotic_oidc_configuration (id, type, name, provider, clientId, secretNameRef, authority, enabled, created, updated) VALUES ('google-signup', 'ORG_SIGNUP', 'Google', 'google', '1018531658131-komame5nk0m59fkp4836b4hrci0r538r.apps.googleusercontent.com', 'google-platform', 'https://accounts.google.com', true, '2026-12-11', '2026-12-11') WITH REFRESH;

INSERT INTO kinotic_oidc_configuration (id, type, name, provider, clientId, secretNameRef, authority, enabled, created, updated) VALUES ('entra-signup', 'ORG_SIGNUP', 'Microsoft', 'azure-ad', 'f24706cc-55ff-4d17-b72c-11ddfa87966a', 'entra-platform', 'https://login.microsoftonline.com/common/v2.0', true, '2026-12-11', '2026-12-11') WITH REFRESH;
