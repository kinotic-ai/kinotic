package org.kinotic.domain.api.services.security;

import io.vertx.core.Future;
import org.kinotic.authz.api.model.AuthzModel;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.security.AccessOwner;
import org.kinotic.domain.api.model.security.Group;

import java.util.function.Supplier;

/**
 * The groups an organization or one of its applications keeps: each a row naming it, and the membership it has in
 * its owner's store, where a grant made to the group reaches every member. An application also has a default
 * group, which every user of the application joins when created. Checks no participant.
 */
public interface GroupService {

    /**
     * A page of the owner's groups.
     *
     * @param owner    the organization or the application
     * @param pageable the page to return
     */
    Future<Page<Group>> findGroups(AccessOwner owner, Pageable pageable);

    /**
     * The row of the owner's group {@code groupId}.
     *
     * @param owner   the organization or the application
     * @param groupId the group's id
     * @return a future emitting the row, or failing with {@link IllegalArgumentException} when the owner has no
     *         group by that id
     */
    Future<Group> requireGroup(AccessOwner owner, String groupId);

    /**
     * Creates a group of the owner's, which starts with no members, or edits the name and the description of one.
     * An edit of a group deleted meanwhile writes nothing.
     *
     * @param owner the organization or the application
     * @param group the group's name and description; an id of null creates the group
     * @return a future emitting the saved row, or failing with {@link IllegalArgumentException} when the owner has
     *         no group by the id
     */
    Future<Group> saveGroup(AccessOwner owner, Group group);

    /**
     * Deletes a group of the owner's that no grant holds: its membership first and then its row, so a group whose
     * row outlives its members reaches nobody. A grant to the group made at the same moment either is made first,
     * and refuses the deletion, or finds the group gone.
     *
     * @param owner   the organization or the application
     * @param groupId the group's id
     * @param model   the model the owner's store runs
     * @return a future failing with {@link IllegalArgumentException} when the owner has no group by that id or the
     *         group is an application's default group, and with {@link IllegalStateException} when a grant still
     *         holds it
     */
    Future<Void> deleteGroup(AccessOwner owner, String groupId, AuthzModel model);

    /**
     * Runs a change that needs the group to exist, a grant made to it or a member added to it, while no deletion
     * of the group is under way, so a deletion finds every grant made to the group and nothing is written for a
     * group whose row is gone.
     *
     * @param owner   the organization or the application
     * @param groupId the group's id
     * @param change  makes the change
     * @return what the change completes with, or a failure with {@link IllegalArgumentException} when the owner
     *         has no group by that id
     */
    <T> Future<T> whileGroupKept(AccessOwner owner, String groupId, Supplier<Future<T>> change);

    /**
     * Adds a user to a group of the owner's. A user already in the group is left as it is. Whether the user is one
     * of the owner's is the caller's to check.
     *
     * @param owner   the organization or the application
     * @param groupId the group's id
     * @param userId  the user's identity id
     */
    Future<Void> addMember(AccessOwner owner, String groupId, String userId);

    /**
     * Removes a user from a group of the owner's. A user not in the group is left as it is.
     *
     * @param owner   the organization or the application
     * @param groupId the group's id
     * @param userId  the user's identity id
     */
    Future<Void> removeMember(AccessOwner owner, String groupId, String userId);

    /**
     * Gives an application its default group, the one {@link org.kinotic.domain.api.utils.AuthzGraphUtil#defaultGroupId}
     * names. An application that has it keeps it as it is.
     *
     * @param application the application
     * @return a future emitting the group's row
     */
    Future<Group> ensureDefaultGroup(Application application);

}
