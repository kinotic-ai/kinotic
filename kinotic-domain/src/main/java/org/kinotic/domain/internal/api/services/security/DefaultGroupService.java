package org.kinotic.domain.internal.api.services.security;

import io.vertx.core.Future;
import lombok.RequiredArgsConstructor;
import org.kinotic.authz.api.model.AuthzModel;
import org.kinotic.authz.api.model.AuthzNameUtil;
import org.kinotic.authz.api.model.Subject;
import org.kinotic.authz.api.model.SubjectType;
import org.kinotic.authz.api.services.ObjectLockService;
import org.kinotic.authz.api.services.RelationshipService;
import org.kinotic.core.api.crud.Page;
import org.kinotic.core.api.crud.Pageable;
import org.kinotic.domain.api.model.Application;
import org.kinotic.domain.api.model.security.AccessOwner;
import org.kinotic.domain.api.model.security.Group;
import org.kinotic.domain.api.repositories.GroupRepository;
import org.kinotic.domain.api.services.security.GroupService;
import org.kinotic.domain.api.utils.AuthzGraphUtil;
import org.kinotic.idl.api.utils.AuthzConstants;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

@Component
@RequiredArgsConstructor
public class DefaultGroupService implements GroupService {

    private static final String DEFAULT_GROUP_NAME = "Default";
    private static final String DEFAULT_GROUP_DESCRIPTION = "Every user joins this group when created, so its roles are what a new user starts with";

    private final GroupRepository groups;
    private final RelationshipService relationships;
    private final ObjectLockService locks;

    @Override
    public Future<Page<Group>> findGroups(AccessOwner owner, Pageable pageable) {
        return groups.findAllOf(owner, pageable);
    }

    @Override
    public Future<Group> requireGroup(AccessOwner owner, String groupId) {
        return groups.findById(groupId, owner.organizationId()).map(group -> {
            if (group == null || !Objects.equals(owner.applicationId(), group.getApplicationId())) {
                throw new IllegalArgumentException("No group of the " + owner.type() + " has id " + groupId);
            }
            return group;
        });
    }

    @Override
    public Future<Group> saveGroup(AccessOwner owner, Group group) {
        Future<Group> ret;
        if (group.getId() == null) {
            ret = write(created(owner, UUID.randomUUID().toString()), group.getName(), group.getDescription());
        } else {
            // under the lock a deletion takes, with the group read under it, so an edit that waited for a deletion
            // finds no group and writes none
            ret = locks.exclusively(groupObject(group.getId()),
                                    () -> requireGroup(owner, group.getId())
                                            .compose(existing -> write(existing, group.getName(), group.getDescription())));
        }
        return ret;
    }

    @Override
    public Future<Void> deleteGroup(AccessOwner owner, String groupId, AuthzModel model) {
        String group = groupObject(groupId);
        return locks.exclusively(group, () -> requireGroup(owner, groupId)
                .compose(row -> {
                    if (row.isDefaultGroup()) {
                        throw new IllegalArgumentException("Group " + groupId + " is the application's default group, which stays while the application does");
                    }
                    return relationships.findBindings(owner.store(), AuthzNameUtil.userset(new Subject(SubjectType.GROUP, groupId)),
                                                      model.bindable().keySet());
                })
                .compose(bindings -> {
                    // a grant is revoked where it was made, so a group a grant still holds stays
                    if (!bindings.isEmpty()) {
                        throw new IllegalStateException("Group " + groupId + " is still held by grants; revoke them first");
                    }
                    return relationships.removeObject(owner.store(), group);
                })
                .compose(v -> groups.deleteByIdSync(groupId, owner.organizationId())));
    }

    @Override
    public <T> Future<T> whileGroupKept(AccessOwner owner, String groupId, Supplier<Future<T>> change) {
        // the group is read once the lock is held, so a change that waited for a deletion finds the group gone
        return locks.exclusively(groupObject(groupId), () -> requireGroup(owner, groupId).compose(row -> change.get()));
    }

    @Override
    public Future<Void> addMember(AccessOwner owner, String groupId, String userId) {
        return whileGroupKept(owner, groupId,
                              () -> relationships.ensure(owner.store(), List.of(AuthzGraphUtil.groupMember(userId, groupId))));
    }

    @Override
    public Future<Void> removeMember(AccessOwner owner, String groupId, String userId) {
        return requireGroup(owner, groupId)
                .compose(row -> relationships.remove(owner.store(), List.of(AuthzGraphUtil.groupMember(userId, groupId))));
    }

    @Override
    public Future<Group> ensureDefaultGroup(Application application) {
        AccessOwner owner = AccessOwner.application(application);
        String groupId = AuthzGraphUtil.defaultGroupId(application.getOrganizationId(), application.getId());
        return groups.findById(groupId, owner.organizationId())
                     .compose(existing -> existing != null
                             ? Future.succeededFuture(existing)
                             : write(created(owner, groupId).setDefaultGroup(true), DEFAULT_GROUP_NAME, DEFAULT_GROUP_DESCRIPTION));
    }

    private static Group created(AccessOwner owner, String groupId) {
        return new Group().setId(groupId)
                          .setOrganizationId(owner.organizationId())
                          .setApplicationId(owner.applicationId())
                          .setCreated(new Date());
    }

    private Future<Group> write(Group row, String name, String description) {
        return groups.saveSync(row.setName(name).setDescription(description).setUpdated(new Date()), row.getOrganizationId());
    }

    private static String groupObject(String groupId) {
        return AuthzNameUtil.object(AuthzConstants.GROUP_TYPE, groupId);
    }
}
