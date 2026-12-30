package org.kinotic.domain.internal.api.services;

import co.elastic.clients.elasticsearch.core.mget.MultiGetOperation;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What a write of an entity's documents does to the secrets they hold.
 *
 * @param documents the documents the write creates, changes or deletes
 * @param values    the value of each secret the write gives, by the new reference the documents carry for it
 * @param kept      the references the write carries over, each of which its document already holds
 */
public record EntitySecretWrite(List<MultiGetOperation> documents,
                                Map<EntitySecretReference, String> values,
                                Set<EntitySecretReference> kept) {

    /** The deletion of documents. */
    public static EntitySecretWrite deletionOf(List<MultiGetOperation> documents) {
        return new EntitySecretWrite(documents, Map.of(), Set.of());
    }
}
