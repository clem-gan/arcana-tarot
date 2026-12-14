package com.gyp.tarot.model;

import com.gyp.tarot.enums.UserRole;
import com.gyp.tarot.enums.UserStatus;

import java.time.LocalDateTime;

/**
 * 对外展示的用户基本信息视图（不含密码哈希）。
 *
 * @param id          用户主键 ID
 * @param username    用户名
 * @param email       邮箱
 * @param nickname    昵称
 * @param avatarUrl   头像地址
 * @param role        用户角色（USER / ADMIN）
 * @param status      账号状态（ACTIVE / DISABLED）
 * @param lastLoginAt 最近登录时间
 * @param createdAt   注册创建时间
 */
public record UserProfileView(
        Long id,
        String username,
        String email,
        String nickname,
        String avatarUrl,
        UserRole role,
        UserStatus status,
        LocalDateTime lastLoginAt,
        LocalDateTime createdAt
) {
}
