package com.gyp.tarot.model;

import com.gyp.tarot.enums.UserStatus;

/**
 * 管理员修改用户状态请求体。
 *
 * @param status 目标状态（ACTIVE / DISABLED）
 */
public record UpdateUserStatusRequest(UserStatus status) {
}
