package com.gyp.tarot.security;

import com.gyp.tarot.enums.UserRole;

/**
 * 已认证用户主体信息，存储于 Redis 登录态及 Spring Security 上下文中。
 *
 * @param userId   数据库用户主键 ID
 * @param username 用户名
 * @param role     用户角色（USER / ADMIN）
 */
public record AuthenticatedUser(
        Long userId,
        String username,
        UserRole role
) {

    /**
     * 判断当前登录用户是否具备管理员角色。
     *
     * @return {@code true} 表示管理员
     */
    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }
}
