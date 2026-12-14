package com.gyp.tarot.model;

import com.gyp.tarot.enums.UserRole;

/**
 * 管理员修改用户角色请求体。
 *
 * @param role 目标角色（USER / ADMIN）
 */
public record UpdateUserRoleRequest(UserRole role) {
}
