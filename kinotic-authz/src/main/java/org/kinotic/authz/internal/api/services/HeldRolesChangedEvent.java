package org.kinotic.authz.internal.api.services;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Says which users of a store may hold roles they did not hold before, published to every node running
 * kinotic-authz so each drops the roles it kept for them and lists them again at their next check.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public final class HeldRolesChangedEvent {

    /**
     * The store whose relationships gave the roles.
     */
    private String store;

    /**
     * The users, as the store names them ({@code user:<id>}), who may hold roles they did not hold before.
     */
    private List<String> users;

    /**
     * True when the change may have given roles to any user of the store, as a grant to a group or to every end
     * user of an application does; {@link #users} is then empty.
     */
    private boolean everyUser;
}
