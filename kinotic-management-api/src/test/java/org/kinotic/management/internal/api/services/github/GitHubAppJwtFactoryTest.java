package org.kinotic.management.internal.api.services.github;

import io.vertx.core.Vertx;
import io.vertx.core.buffer.Buffer;
import io.vertx.core.json.JsonObject;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.kinotic.management.api.config.GithubProperties;
import org.kinotic.management.internal.api.services.github.client.GitHubAppJwtFactory;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The App JWT is signed with RS256 by the App's key in either PEM format, names the App, spans the ten minutes GitHub
 * allows, and is reused until it is due for a refresh; a key that cannot be read is refused.
 */
class GitHubAppJwtFactoryTest {

    private static final String APP_ID = "123456";
    // the length of the PKCS#8 header the JDK writes ahead of a 2048-bit key's PKCS#1 bytes
    private static final int PKCS8_HEADER_LENGTH = 26;
    private static final Vertx vertx = Vertx.vertx();

    private final KeyPair appKey = rsa2048();

    @AfterAll
    static void closeVertx() {
        vertx.close().await();
    }

    @Test
    void aPkcs8KeySignsTheAppJwt() throws Exception {
        assertSignedByTheApp(factory(pem("PRIVATE KEY", appKey.getPrivate().getEncoded())).getAppJwt());
    }

    @Test
    void aPkcs1KeySignsTheAppJwt() throws Exception {
        byte[] pkcs8 = appKey.getPrivate().getEncoded();
        byte[] pkcs1 = Arrays.copyOfRange(pkcs8, PKCS8_HEADER_LENGTH, pkcs8.length);
        assertSignedByTheApp(factory(pem("RSA PRIVATE KEY", pkcs1)).getAppJwt());
    }

    @Test
    void theAppJwtIsReusedUntilItIsDueForARefresh() {
        GitHubAppJwtFactory factory = factory(pem("PRIVATE KEY", appKey.getPrivate().getEncoded()));
        assertSame(factory.getAppJwt(), factory.getAppJwt());
    }

    @Test
    void aKeyThatCannotBeReadIsRefused() {
        assertThrows(IllegalStateException.class, () -> factory("-").getAppJwt());
    }

    private void assertSignedByTheApp(String jwt) throws GeneralSecurityException {
        String[] segments = jwt.split("\\.");
        assertEquals(3, segments.length);

        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initVerify(appKey.getPublic());
        signature.update((segments[0] + "." + segments[1]).getBytes(StandardCharsets.US_ASCII));
        assertTrue(signature.verify(Base64.getUrlDecoder().decode(segments[2])));

        assertEquals("RS256", json(segments[0]).getString("alg"));
        JsonObject claims = json(segments[1]);
        assertEquals(APP_ID, claims.getString("iss"));
        assertTrue(claims.getLong("iat") < Instant.now().getEpochSecond());
        assertEquals(600, claims.getLong("exp") - claims.getLong("iat"));
    }

    private static GitHubAppJwtFactory factory(String privateKey) {
        return new GitHubAppJwtFactory(new GithubProperties().setAppId(APP_ID).setAppPrivateKey(privateKey), vertx);
    }

    private static JsonObject json(String segment) {
        return new JsonObject(Buffer.buffer(Base64.getUrlDecoder().decode(segment)));
    }

    private static String pem(String type, byte[] der) {
        return "-----BEGIN " + type + "-----\n"
                + Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII)).encodeToString(der)
                + "\n-----END " + type + "-----\n";
    }

    private static KeyPair rsa2048() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
