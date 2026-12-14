package com.gyp.tarot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gyp.tarot.entity.TarotSessionEntity;
import com.gyp.tarot.entity.TarotSpreadEntity;
import com.gyp.tarot.entity.UserEntity;
import com.gyp.tarot.enums.AiGuardConstant;
import com.gyp.tarot.enums.ApiPathConstant;
import com.gyp.tarot.enums.AuthConstant;
import com.gyp.tarot.enums.UserRole;
import com.gyp.tarot.enums.UserStatus;
import com.gyp.tarot.mapper.TarotSessionMapper;
import com.gyp.tarot.mapper.TarotSpreadMapper;
import com.gyp.tarot.mapper.UserMapper;
import com.gyp.tarot.model.PageResponse;
import com.gyp.tarot.model.TarotSessionSummaryView;
import com.gyp.tarot.model.UserProfileView;
import com.gyp.tarot.security.AuthStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 管理员后台业务服务，提供用户分页管理、状态禁用/启用、角色调整与全局会话审计功能。
 */
@Service
public class AdminService {

    /**
     * 用户数据访问 Mapper。
     */
    private final UserMapper userMapper;

    /**
     * 占卜会话主表 Mapper。
     */
    private final TarotSessionMapper sessionMapper;

    /**
     * 牌阵定义表 Mapper。
     */
    private final TarotSpreadMapper spreadMapper;

    /**
     * 认证状态存储组件。
     */
    private final AuthStore authStore;

    /**
     * 构造管理员后台业务服务。
     *
     * @param userMapper    用户 Mapper
     * @param sessionMapper 会话 Mapper
     * @param spreadMapper  牌阵 Mapper
     * @param authStore     认证状态存储
     */
    public AdminService(
            UserMapper userMapper,
            TarotSessionMapper sessionMapper,
            TarotSpreadMapper spreadMapper,
            AuthStore authStore
    ) {
        this.userMapper = userMapper;
        this.sessionMapper = sessionMapper;
        this.spreadMapper = spreadMapper;
        this.authStore = authStore;
    }

    /**
     * 分页查询系统用户列表，支持关键字、角色与状态筛选。
     *
     * @param page    页码
     * @param size    每页条数
     * @param keyword 搜索关键字（用户名/昵称/邮箱）
     * @param role    角色筛选
     * @param status  状态筛选
     * @return 用户分页列表视图
     */
    public PageResponse<UserProfileView> listUsers(
            long page,
            long size,
            String keyword,
            UserRole role,
            UserStatus status
    ) {
        long safePage = Math.max(page, ApiPathConstant.MIN_PAGE);
        long safeSize = Math.min(Math.max(size, ApiPathConstant.MIN_PAGE_SIZE), ApiPathConstant.MAX_PAGE_SIZE);
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();

        LambdaQueryWrapper<UserEntity> wrapper = new LambdaQueryWrapper<UserEntity>()
                .eq(role != null, UserEntity::getRole, role)
                .eq(status != null, UserEntity::getStatus, status)
                .and(kw != null, w -> w
                        .like(UserEntity::getUsername, kw)
                        .or()
                        .like(UserEntity::getNickname, kw)
                        .or()
                        .like(UserEntity::getEmail, kw))
                .orderByDesc(UserEntity::getId);

        Page<UserEntity> result = userMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        List<UserProfileView> records = result.getRecords().stream()
                .map(AuthService::toProfileView)
                .toList();
        return new PageResponse<>(result.getCurrent(), result.getSize(), result.getTotal(), records);
    }

    /**
     * 修改指定用户的账号状态；禁用时同步清空其在 Redis 中的全部登录令牌。
     *
     * @param operatorId   当前管理员 ID
     * @param targetUserId 目标用户 ID
     * @param newStatus    目标状态
     * @return 更新后的用户资料视图
     */
    public UserProfileView updateUserStatus(Long operatorId, Long targetUserId, UserStatus newStatus) {
        if (newStatus == null) {
            throw new IllegalArgumentException(AuthConstant.ERROR_TARGET_STATUS_NULL.getValue());
        }
        if (Objects.equals(operatorId, targetUserId) && newStatus == UserStatus.DISABLED) {
            throw new IllegalArgumentException(AuthConstant.ERROR_CANNOT_DISABLE_SELF.getValue());
        }
        UserEntity target = userMapper.selectById(targetUserId);
        if (target == null) {
            throw new IllegalArgumentException(AuthConstant.ERROR_TARGET_USER_NOT_FOUND.getValue().formatted(targetUserId));
        }
        target.setStatus(newStatus);
        userMapper.updateById(target);
        if (newStatus == UserStatus.DISABLED) {
            authStore.revokeAllUserTokens(targetUserId);
        }
        return AuthService.toProfileView(target);
    }

    /**
     * 修改指定用户的角色；变更后同步清空其 Redis 令牌使新权限立即生效。
     *
     * @param operatorId   当前管理员 ID
     * @param targetUserId 目标用户 ID
     * @param newRole      目标角色
     * @return 更新后的用户资料视图
     */
    public UserProfileView updateUserRole(Long operatorId, Long targetUserId, UserRole newRole) {
        if (newRole == null) {
            throw new IllegalArgumentException(AuthConstant.ERROR_TARGET_ROLE_NULL.getValue());
        }
        if (Objects.equals(operatorId, targetUserId) && newRole != UserRole.ADMIN) {
            throw new IllegalArgumentException(AuthConstant.ERROR_CANNOT_DEMOTE_SELF.getValue());
        }
        UserEntity target = userMapper.selectById(targetUserId);
        if (target == null) {
            throw new IllegalArgumentException(AuthConstant.ERROR_TARGET_USER_NOT_FOUND.getValue().formatted(targetUserId));
        }
        target.setRole(newRole);
        userMapper.updateById(target);
        authStore.revokeAllUserTokens(targetUserId);
        return AuthService.toProfileView(target);
    }

    /**
     * 分页查询全平台占卜会话列表，可选按 {@code userId} 筛选。
     *
     * @param page   页码
     * @param size   每页条数
     * @param userId 可选用户 ID
     * @return 占卜会话摘要分页列表
     */
    public PageResponse<TarotSessionSummaryView> listAllSessions(long page, long size, Long userId) {
        return listAllSessions(page, size, userId, null);
    }

    /**
     * 分页查询全平台占卜会话列表，支持按 {@code userId} 与关键字过滤并关联用户昵称及回答摘要。
     *
     * @param page    页码
     * @param size    每页条数
     * @param userId  可选用户 ID
     * @param keyword 可选问题或回答摘要关键字
     * @return 占卜会话摘要分页列表
     */
    public PageResponse<TarotSessionSummaryView> listAllSessions(long page, long size, Long userId, String keyword) {
        long safePage = Math.max(page, ApiPathConstant.MIN_PAGE);
        long safeSize = Math.min(Math.max(size, ApiPathConstant.MIN_PAGE_SIZE), ApiPathConstant.MAX_PAGE_SIZE);
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();

        Page<TarotSessionEntity> result = sessionMapper.selectPage(
                new Page<>(safePage, safeSize),
                new LambdaQueryWrapper<TarotSessionEntity>()
                        .eq(userId != null, TarotSessionEntity::getUserId, userId)
                        .and(kw != null, w -> w
                                .like(TarotSessionEntity::getQuestion, kw)
                                .or()
                                .like(TarotSessionEntity::getSummary, kw))
                        .orderByDesc(TarotSessionEntity::getId)
        );
        List<TarotSessionEntity> sessions = result.getRecords();
        Set<Long> spreadIds = sessions.stream()
                .map(TarotSessionEntity::getSpreadId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, TarotSpreadEntity> spreadMap = spreadIds.isEmpty()
                ? Map.of()
                : spreadMapper.selectByIds(spreadIds).stream()
                        .collect(Collectors.toMap(TarotSpreadEntity::getId, s -> s));

        Set<Long> userIds = sessions.stream()
                .map(TarotSessionEntity::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, UserEntity> userMap = userIds.isEmpty()
                ? Map.of()
                : userMapper.selectByIds(userIds).stream()
                        .collect(Collectors.toMap(UserEntity::getId, u -> u));

        List<TarotSessionSummaryView> views = sessions.stream()
                .map(s -> {
                    TarotSpreadEntity spread = s.getSpreadId() == null ? null : spreadMap.get(s.getSpreadId());
                    UserEntity user = s.getUserId() == null ? null : userMap.get(s.getUserId());
                    return new TarotSessionSummaryView(
                            s.getSessionId(),
                            s.getUserId(),
                            user != null ? user.getUsername() : AiGuardConstant.LABEL_GUEST_ZH,
                            user != null ? user.getNickname() : AiGuardConstant.LABEL_GUEST_ZH,
                            s.getQuestion(),
                            s.getSummary(),
                            spread != null ? spread.getCode() : null,
                            spread != null ? spread.getName() : null,
                            s.getStatus(),
                            s.getCreatedAt(),
                            s.getUpdatedAt()
                    );
                })
                .toList();
        return new PageResponse<>(result.getCurrent(), result.getSize(), result.getTotal(), views);
    }
}
