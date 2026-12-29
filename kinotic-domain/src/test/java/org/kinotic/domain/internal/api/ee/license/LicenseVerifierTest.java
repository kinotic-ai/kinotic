package org.kinotic.domain.internal.api.ee.license;

import io.vertx.core.Vertx;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.auth.JWTOptions;
import io.vertx.ext.auth.PubSecKeyOptions;
import io.vertx.ext.auth.jwt.JWTAuth;
import io.vertx.ext.auth.jwt.JWTAuthOptions;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.kinotic.domain.api.model.license.EnterpriseFeature;
import org.kinotic.domain.api.model.license.License;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.spec.ECGenParameterSpec;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers {@link LicenseVerifier#verify(String)}: a key signed with the trusted key yields its licensee, issue time,
 * expiry, grace period end and the features this server knows, a key in or past its grace period still yields its
 * license, a key bound to the verifier's cluster or to none is accepted, and a key that is malformed, unsigned, altered,
 * signed with another key or algorithm, before its nbf, naming no licensee, holding a claim that cannot be read, or
 * bound to another cluster is refused.
 */
class LicenseVerifierTest {

    private static final String CLUSTER_ID = "6f1c2b9e-3d4a-4c5b-8e7f-0a1b2c3d4e5f";
    private static final Vertx vertx = Vertx.vertx();

    private final KeyPair trusted = p256();
    private final String trustedPublicKey = pem("PUBLIC KEY", trusted.getPublic());
    private final LicenseVerifier verifier = new LicenseVerifier(vertx, trustedPublicKey, CLUSTER_ID);

    @AfterAll
    static void closeVertx() {
        vertx.close().await();
    }

    @Test
    void aSignedKeyYieldsItsLicense() {
        Instant issuedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant expiresAt = issuedAt.plus(365, ChronoUnit.DAYS);
        License license = verifier.verify(sign(claims("Acme", expiresAt, "ENTERPRISE_IDENTITY_PROVIDERS", "A_FEATURE_OF_A_NEWER_SERVER")
                                                       .put("iat", issuedAt.getEpochSecond())));
        assertEquals("Acme", license.getLicensee());
        assertEquals(issuedAt, license.getIssuedAt().toInstant());
        assertEquals(expiresAt, license.getExpiresAt().toInstant());
        assertEquals(expiresAt.plus(LicenseVerifier.GRACE_PERIOD), license.getGraceEndsAt().toInstant());
        assertEquals(Set.of(EnterpriseFeature.ENTERPRISE_IDENTITY_PROVIDERS), license.getFeatures());
    }

    @Test
    void theWildcardTurnsOnEveryFeature() {
        String key = sign(claims("Kinotic Evaluation", inDays(1), LicenseVerifier.ALL_FEATURES));
        assertEquals(EnumSet.allOf(EnterpriseFeature.class), verifier.verify(key).getFeatures());
    }

    @Test
    void aKeySignedWithAnotherKeyIsRefused() {
        String key = sign(p256(), claims("Acme", inDays(1), "AZURE_KEY_VAULT"));
        assertThrows(IllegalArgumentException.class, () -> verifier.verify(key));
    }

    @Test
    void aMalformedKeyIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> verifier.verify(""));
        assertThrows(IllegalArgumentException.class, () -> verifier.verify("not-a-license-key"));
        assertThrows(IllegalArgumentException.class, () -> verifier.verify("not.a.license-key"));
    }

    @Test
    void anUnsignedKeyIsRefused() {
        String unsigned = segment(new JsonObject().put("alg", "none")) + "." + segment(claims("Acme", inDays(1)));
        assertThrows(IllegalArgumentException.class, () -> verifier.verify(unsigned));
        assertThrows(IllegalArgumentException.class, () -> verifier.verify(unsigned + "."));
    }

    @Test
    void anAlteredKeyIsRefused() {
        String[] signed = sign(claims("Acme", inDays(1))).split("\\.");
        String altered = signed[0] + "." + segment(claims("Acme", inDays(365), LicenseVerifier.ALL_FEATURES)) + "." + signed[2];
        assertThrows(IllegalArgumentException.class, () -> verifier.verify(altered));
    }

    // the public key is no secret, so a key that uses it as an HMAC secret proves nothing about who signed it
    @Test
    void aKeySignedWithThePublicKeyAsAnHmacSecretIsRefused() {
        String key = JWTAuth.create(vertx, new JWTAuthOptions()
                                    .addPubSecKey(new PubSecKeyOptions().setAlgorithm("HS256").setBuffer(trustedPublicKey)))
                            .generateToken(claims("Acme", inDays(1)), new JWTOptions().setAlgorithm("HS256"));
        assertThrows(IllegalArgumentException.class, () -> verifier.verify(key));
    }

    @Test
    void aKeyInItsGracePeriodIsAccepted() {
        License license = verifier.verify(sign(claims("Acme", inDays(-13), "AZURE_KEY_VAULT")));
        assertTrue(license.getGraceEndsAt().toInstant().isAfter(Instant.now()));
    }

    @Test
    void aKeyPastItsGracePeriodYieldsAnExpiredLicense() {
        Instant expiresAt = Instant.now().minus(LicenseVerifier.GRACE_PERIOD).minus(1, ChronoUnit.HOURS);
        License license = verifier.verify(sign(claims("Acme", expiresAt, "AZURE_KEY_VAULT")));
        assertTrue(license.getGraceEndsAt().toInstant().isBefore(Instant.now()));
    }

    @Test
    void aKeyNamingNoLicenseeOrExpiryIsRefused() {
        JsonObject noLicensee = claims("Acme", inDays(1));
        noLicensee.remove("sub");
        JsonObject noExpiry = claims("Acme", inDays(1));
        noExpiry.remove("exp");
        assertThrows(IllegalArgumentException.class, () -> verifier.verify(sign(noLicensee)));
        assertThrows(IllegalArgumentException.class, () -> verifier.verify(sign(noExpiry)));
    }

    @Test
    void aKeyBeforeItsNotBeforeIsRefused() {
        String key = sign(claims("Acme", inDays(30)).put("nbf", inDays(1).getEpochSecond()));
        assertThrows(IllegalArgumentException.class, () -> verifier.verify(key));
    }

    @Test
    void aKeyWithAMalformedClaimIsRefused() {
        assertRefused(claims("Acme", inDays(1)).put("features", LicenseVerifier.ALL_FEATURES));
        assertRefused(claims("Acme", inDays(1)).put("exp", "tomorrow"));
        assertRefused(claims("Acme", inDays(1)).put("iat", "today"));
        assertRefused(claims("Acme", inDays(1)).put("nbf", "today"));
        assertRefused(claims("Acme", inDays(1)).putNull("exp"));
        assertRefused(claims("Acme", inDays(1)).putNull("iat"));
        assertRefused(claims("Acme", inDays(1)).putNull("nbf"));
        assertRefused(claims("Acme", inDays(1)).put("clusterId", 42));
        // past the latest time an Instant holds
        assertRefused(claims("Acme", inDays(1)).put("exp", Long.MAX_VALUE));
    }

    @Test
    void aKeyBoundToTheClusterYieldsItsCluster() {
        assertEquals(CLUSTER_ID, verifier.verify(keyBoundTo(CLUSTER_ID)).getClusterId());
        assertNull(verifier.verify(sign(claims("Acme", inDays(1)))).getClusterId());
    }

    @Test
    void aKeyBoundToAnotherClusterIsRefused() {
        String key = keyBoundTo("0b9a8c7d-6e5f-4a3b-2c1d-0e9f8a7b6c5d");
        assertThrows(IllegalArgumentException.class, () -> verifier.verify(key));
        // a cluster outside Kubernetes has no id, so it runs only on a key bound to no cluster
        LicenseVerifier outsideKubernetes = new LicenseVerifier(vertx, trustedPublicKey, null);
        assertThrows(IllegalArgumentException.class, () -> outsideKubernetes.verify(keyBoundTo(CLUSTER_ID)));
    }

    private void assertRefused(JsonObject claims) {
        String key = sign(claims);
        assertThrows(IllegalArgumentException.class, () -> verifier.verify(key), claims::encode);
    }

    private String keyBoundTo(String clusterId) {
        return sign(claims("Acme", inDays(30), LicenseVerifier.ALL_FEATURES).put("clusterId", clusterId));
    }

    private String sign(JsonObject claims) {
        return sign(trusted, claims);
    }

    private static String sign(KeyPair signer, JsonObject claims) {
        return JWTAuth.create(vertx, new JWTAuthOptions()
                              .addPubSecKey(new PubSecKeyOptions().setAlgorithm("ES256")
                                                                  .setBuffer(pem("PRIVATE KEY", signer.getPrivate()))))
                      .generateToken(claims, new JWTOptions().setAlgorithm("ES256").setNoTimestamp(true));
    }

    private static JsonObject claims(String licensee, Instant expiresAt, String... features) {
        return new JsonObject().put("sub", licensee)
                               .put("exp", expiresAt.getEpochSecond())
                               .put("features", JsonArray.of((Object[]) features));
    }

    private static Instant inDays(int days) {
        return Instant.now().plus(days, ChronoUnit.DAYS);
    }

    private static String segment(JsonObject json) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(json.encode().getBytes(StandardCharsets.UTF_8));
    }

    private static String pem(String type, Key key) {
        return "-----BEGIN " + type + "-----\n" + Base64.getEncoder().encodeToString(key.getEncoded()) + "\n-----END " + type + "-----\n";
    }

    private static KeyPair p256() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
            generator.initialize(new ECGenParameterSpec("secp256r1"));
            return generator.generateKeyPair();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
