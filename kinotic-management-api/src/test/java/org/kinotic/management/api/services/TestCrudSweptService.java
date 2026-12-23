package org.kinotic.management.api.services;

import org.kinotic.core.api.crud.CrudService;
import org.kinotic.domain.api.model.Application;
import org.kinotic.idl.api.annotations.AuthzResource;
import org.kinotic.idl.api.annotations.McpTool;
import org.kinotic.idl.api.utils.AuthzConstants;

/**
 * Created by Navíd Mitchell 🤪 on 7/27/26.
 */
@McpTool
@AuthzResource(resourceType = AuthzConstants.APPLICATION_TYPE, parent = AuthzConstants.ORGANIZATION_TYPE)
public interface TestCrudSweptService extends CrudService<Application, String> {
}
