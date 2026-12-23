package org.kinotic.idl.internal.support;

import java.util.concurrent.CompletableFuture;

/**
 * Created by Navíd Mitchell 🤪 on 7/26/26.
 */
public interface GenericCrudService<T, ID> {

    /**
     * Saves the given value.
     *
     * @param value the whole value, as it is to be stored
     */
    CompletableFuture<T> save(T value);

    /**
     * Finds the entity with the given id.
     *
     * @param id the entity's id
     */
    CompletableFuture<T> findById(ID id);

}
