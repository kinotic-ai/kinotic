package org.kinotic.domain.internal.api.ee.license;

import io.vertx.core.Future;
import io.vertx.core.Vertx;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import io.vertx.ext.auth.JWTOptions;
import io.vertx.ext.auth.PubSecKeyOptions;
import io.vertx.ext.auth.User;
import io.vertx.ext.auth.authentication.TokenCredentials;
import io.vertx.ext.auth.jwt.JWTAuth;
import io.vertx.ext.auth.jwt.JWTAuthOptions;
import org.apache.commons.lang3.StringUtils;
import org.kinotic.domain.api.model.license.EnterpriseFeature;
import org.kinotic.domain.api.model.license.License;

import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.EnumSet;
import java.util.Set;

/**
 * Verifies Kinotic Enterprise License keys for one cluster. A key is a JWT signed with ES256 by Minds Ignited's EC
 * P-256 license signing key: its {@code sub} names the licensee, its {@code clusterId}, when present, is the id of the
 * one cluster it works on, its {@code iat} is when it was issued, its {@code exp} is when the license expires, and its
 * {@code features} claim lists the {@link EnterpriseFeature} names it turns on, or {@value #ALL_FEATURES} for every
 * feature the server knows.
 */
public class LicenseVerifier {

    // X.509 SubjectPublicKeyInfo of Minds Ignited's EC P-256 license signing key (the kinotic-license-signing key in
    // the platform Key Vault, deployment/terraform/azure/global/license.tf)
    private static final String TRUSTED_PUBLIC_KEY = """
            -----BEGIN PUBLIC KEY-----
            MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAEE/z6wLmdRF5jILGpPRiy97WHd5XsuLxhZHyKz0t5GTMUPtSNSYiIuPBVFrr4U8BQz86QtihaP+BU+JlPkKaX5g==
            -----END PUBLIC KEY-----
            """;

    private static final String ALGORITHM = "ES256";
    private static final String FEATURES_CLAIM = "features";
    private static final String CLUSTER_ID_CLAIM = "clusterId";

    /** The {@code features} entry that turns on every Enterprise Feature. */
    public static final String ALL_FEATURES = "*";

    /** How long after its expiry a license keeps its features on. */
    public static final Duration GRACE_PERIOD = Duration.ofDays(14);

    private final JWTAuth jwtAuth;
    private final String clusterId;

    /**
     * @param publicKeyPem the EC P-256 public key license keys are signed with, as PEM
     * @param clusterId    the id of the cluster the keys are verified for, or {@code null} when the cluster has none
     */
    public LicenseVerifier(Vertx vertx, String publicKeyPem, String clusterId) {
        this.jwtAuth = JWTAuth.create(vertx, new JWTAuthOptions()
                .addPubSecKey(new PubSecKeyOptions().setAlgorithm(ALGORITHM).setBuffer(publicKeyPem))
                // an expired key still yields its license; this turns off the nbf check too, which verify makes itself
                .setJWTOptions(new JWTOptions().setIgnoreExpiration(true)));
        this.clusterId = clusterId;
    }

    /**
     * A verifier that trusts Minds Ignited's license signing key, for the cluster with the id.
     *
     * @param clusterId the cluster's id, or {@code null} when the cluster has none
     */
    public static LicenseVerifier trusted(Vertx vertx, String clusterId) {
        return new LicenseVerifier(vertx, TRUSTED_PUBLIC_KEY, clusterId);
    }

    /**
     * The license {@code key} holds, whether or not it has expired, with its grace period ending {@link #GRACE_PERIOD}
     * after its expiry. Its {@link License#getStatus() status} is left unset.
     *
     * @throws IllegalArgumentException when the key is not signed with the trusted key, is malformed, is not valid yet
     *                                  by its {@code nbf}, names no licensee or no expiry, holds a claim that cannot
     *                                  be read, or is bound to a cluster other than this verifier's
     */
    public License verify(String key) {
        try {
            return licenseOf(authenticatedClaims(key));
        } catch (ClassCastException | DateTimeException e) {
            // JsonObject's getters throw the first for a claim of another type, which JWTAuth lets through for exp, iat
            // and nbf, and Instant the second for a time out of its range
            throw new IllegalArgumentException("The license key holds a claim that cannot be read", e);
        }
    }

    private JsonObject authenticatedClaims(String key) {
        // JWTAuth verifies on the calling thread, so the future is complete here; one that is not is refused
        Future<User> verified = jwtAuth.authenticate(new TokenCredentials(key));
        if (!verified.succeeded()) {
            throw new IllegalArgumentException("The license key is malformed or is not signed by Minds Ignited", verified.cause());
        }
        return verified.result().attributes().getJsonObject("accessToken");
    }

    private License licenseOf(JsonObject claims) {
        Date notBefore = dateOf(claims, "nbf");
        if (notBefore != null && notBefore.toInstant().isAfter(Instant.now())) {
            throw new IllegalArgumentException("The license key is not valid before " + notBefore.toInstant());
        }
        String licensee = claims.getString("sub");
        Date expiresAt = dateOf(claims, "exp");
        if (StringUtils.isBlank(licensee) || expiresAt == null) {
            throw new IllegalArgumentException("A license key names its licensee in sub and its expiry in exp");
        }
        String boundTo = claims.getString(CLUSTER_ID_CLAIM);
        if (boundTo != null && !boundTo.equals(clusterId)) {
            throw new IllegalArgumentException(clusterId != null
                    ? "The license key is for the cluster " + boundTo + ", and this cluster's id is " + clusterId
                    : "The license key is for the cluster " + boundTo + ", and this cluster has no cluster id: it is not running on Kubernetes,"
                            + " or it could not read its kube-system namespace");
        }
        return new License().setLicensee(licensee)
                            .setClusterId(boundTo)
                            .setIssuedAt(dateOf(claims, "iat"))
                            .setExpiresAt(expiresAt)
                            .setGraceEndsAt(Date.from(expiresAt.toInstant().plus(GRACE_PERIOD)))
                            .setFeatures(features(claims));
    }

    // RFC 7519 section 2: a NumericDate counts seconds since the epoch
    private static Date dateOf(JsonObject claims, String claim) {
        Long seconds = claims.getLong(claim);
        return seconds != null ? Date.from(Instant.ofEpochSecond(seconds)) : null;
    }

    // a key may name features a newer server knows; this server turns on the ones it knows
    private static Set<EnterpriseFeature> features(JsonObject claims) {
        JsonArray named = claims.getJsonArray(FEATURES_CLAIM);
        Set<EnterpriseFeature> ret;
        if (named != null && named.contains(ALL_FEATURES)) {
            ret = EnumSet.allOf(EnterpriseFeature.class);
        } else {
            ret = EnumSet.noneOf(EnterpriseFeature.class);
            if (named != null) {
                for (Object name : named) {
                    for (EnterpriseFeature feature : EnterpriseFeature.values()) {
                        if (feature.name().equals(name)) {
                            ret.add(feature);
                        }
                    }
                }
            }
        }
        return ret;
    }
}
