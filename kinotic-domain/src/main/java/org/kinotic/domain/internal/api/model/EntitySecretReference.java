package org.kinotic.domain.internal.api.model;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Names one secret of one entity document: the value the document carries where the secret belongs, together with
 * the document it is held for. A reference copied into another document names no secret there.
 *
 * @param documentId the Elasticsearch {@code _id} of the document
 * @param reference  what the document's field carries, as {@link #newReference()} makes it
 */
public record EntitySecretReference(String documentId, String reference) {

    private static final String PREFIX = "secret:";
    private static final Pattern REFERENCE = Pattern.compile(PREFIX + "[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}");

    /** A reference no other secret has. */
    public static String newReference() {
        return PREFIX + UUID.randomUUID();
    }

    /** Whether a field's value is a reference to a secret rather than a secret itself. */
    public static boolean isReference(String value) {
        return REFERENCE.matcher(value).matches();
    }

    /** The key of the secret within its entity's scope of the secret storage. */
    public String storageKey() {
        return documentId + ":" + reference;
    }
}
