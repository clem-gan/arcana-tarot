package com.gyp.tarot.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.gyp.tarot.config.TarotAuthProperties;
import com.gyp.tarot.entity.UserEntity;
import com.gyp.tarot.enums.AiGuardConstant;
import com.gyp.tarot.enums.AuthConstant;
import com.gyp.tarot.enums.EmailCodePurpose;
import com.gyp.tarot.enums.UserRole;
import com.gyp.tarot.enums.UserStatus;
import com.gyp.tarot.mapper.UserMapper;
import com.gyp.tarot.model.AuthResponse;
import com.gyp.tarot.model.EmailCodeRequest;
import com.gyp.tarot.model.EmailLoginRequest;
import com.gyp.tarot.model.LoginRequest;
import com.gyp.tarot.model.RegisterCodeRequest;
import com.gyp.tarot.model.RegisterCodeResponse;
import com.gyp.tarot.model.RegisterRequest;
import com.gyp.tarot.model.UserProfileView;
import com.gyp.tarot.security.AuthStore;
import com.gyp.tarot.security.AuthenticatedUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * 基于 Redis 的用户注册、登录、验证码与令牌注销服务。
 */
@Service
public class AuthService {

    /**
     * 合法用户名正则表达式。
     */
    private static final Pattern USERNAME_PATTERN = Pattern.compile(AuthConstant.USERNAME_PATTERN);

    /**
     * 合法邮箱正则表达式。
     */
    private static final Pattern EMAIL_PATTERN = Pattern.compile(AuthConstant.EMAIL_PATTERN);

    /**
     * 安全随机数生成器，用于生成 6 位数字验证码。
     */
    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * 用户数据访问 Mapper。
     */
    private final UserMapper userMapper;

    /**
     * BCrypt 密码编码器。
     */
    private final PasswordEncoder passwordEncoder;

    /**
     * 认证状态存储组件。
     */
    private final AuthStore authStore;

    /**
     * 认证配置属性。
     */
    private final TarotAuthProperties authProperties;

    /**
     * 邮件验证码发送服务。
     */
    private final EmailService emailService;

    /**
     * 构造用户认证业务服务。
     *
     * @param userMapper      用户 Mapper
     * @param passwordEncoder 密码编码器
     * @param authStore       认证状态存储
     * @param authProperties  认证配置属性
     * @param emailService    邮件发送服务
     */
    public AuthService(
            UserMapper userMapper,
            PasswordEncoder passwordEncoder,
            AuthStore authStore,
            TarotAuthProperties authProperties,
            EmailService emailService
    ) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.authStore = authStore;
        this.authProperties = authProperties;
        this.emailService = emailService;
    }

    /**
     * 发送分用途的邮箱验证码（兼容单参调用）。
     *
     * @param request 邮箱验证码请求
     * @return 验证码响应
     */
    public RegisterCodeResponse sendEmailCode(EmailCodeRequest request) {
        return sendEmailCode(request, AiGuardConstant.SOURCE_INTERNAL);
    }

    /**
     * 发送分用途的邮箱验证码（支持注册与邮箱登录），防邮箱枚举并限制单 IP/全站发信频次。
     *
     * @param request  邮箱验证码请求
     * @param clientIp 客户端 IP
     * @return 验证码响应
     */
    public RegisterCodeResponse sendEmailCode(EmailCodeRequest request, String clientIp) {
        String email = request != null ? trimToNull(request.email()) : null;
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalArgumentException(AuthConstant.ERROR_INVALID_EMAIL.getValue());
        }
        enforceEmailCodeRateLimits(clientIp);
        String normalizedEmail = email.toLowerCase(Locale.ROOT);
        EmailCodePurpose purpose = request.purpose() != null ? request.purpose() : EmailCodePurpose.REGISTER;
        String purposeKey = purpose.name().toLowerCase(Locale.ROOT);

        long ttlMinutes = authProperties.getRegisterCodeTtlMinutes();
        Duration codeTtl = Duration.ofMinutes(ttlMinutes);
        Duration cooldownTtl = Duration.ofSeconds(authProperties.getRegisterCodeCooldownSeconds());

        if (!authStore.tryAcquireCodeCooldown(purposeKey, normalizedEmail, cooldownTtl)) {
            throw new IllegalArgumentException(AuthConstant.ERROR_CODE_COOLDOWN.getValue());
        }

        try {
            if (purpose == EmailCodePurpose.REGISTER) {
                Long emailCount = userMapper.selectCount(
                        new LambdaQueryWrapper<UserEntity>().eq(UserEntity::getEmail, normalizedEmail)
                );
                if (emailCount != null && emailCount > 0) {
                    // 防枚举与防骚扰：已注册邮箱不报错也不外发邮件，返回统一成功视图且不暴露验证码
                    return new RegisterCodeResponse(normalizedEmail, codeTtl.toSeconds(), null);
                }
            } else {
                UserEntity user = userMapper.selectOne(
                        new LambdaQueryWrapper<UserEntity>().eq(UserEntity::getEmail, normalizedEmail)
                );
                if (user == null || user.getStatus() != UserStatus.ACTIVE) {
                    // 防枚举：未注册或已禁用邮箱不泄露账号状态，也不外发邮件
                    return new RegisterCodeResponse(normalizedEmail, codeTtl.toSeconds(), null);
                }
            }

            String code = String.format(AuthConstant.SIX_DIGIT_FORMAT, secureRandom.nextInt(1_000_000));
            emailService.sendVerificationCode(normalizedEmail, code, purpose, ttlMinutes);
            authStore.saveCode(purposeKey, normalizedEmail, code, codeTtl, Duration.ZERO);

            return new RegisterCodeResponse(
                    normalizedEmail,
                    codeTtl.toSeconds(),
                    authProperties.isExposeDevCode() ? code : null
            );
        } catch (RuntimeException ex) {
            authStore.releaseCodeCooldown(purposeKey, normalizedEmail);
            throw ex;
        }
    }

    /**
     * 生成并向 Redis 写入 6 位注册验证码（兼容单参调用）。
     *
     * @param request 包含目标标识（用户名或邮箱）的请求
     * @return 验证码响应
     */
    public RegisterCodeResponse sendRegisterCode(RegisterCodeRequest request) {
        return sendRegisterCode(request, AiGuardConstant.SOURCE_INTERNAL);
    }

    /**
     * 生成并向 Redis 写入 6 位注册验证码；当目标为合法邮箱时自动发送 HTML 邮件。
     *
     * @param request  包含目标标识（用户名或邮箱）的请求
     * @param clientIp 客户端 IP
     * @return 验证码响应（开发模式开启时附带 {@code devCode}）
     */
    public RegisterCodeResponse sendRegisterCode(RegisterCodeRequest request, String clientIp) {
        String target = request != null ? trimToNull(request.target()) : null;
        if (target == null) {
            throw new IllegalArgumentException(AuthConstant.ERROR_CODE_TARGET_BLANK.getValue());
        }
        if (EMAIL_PATTERN.matcher(target).matches()) {
            return sendEmailCode(new EmailCodeRequest(target, EmailCodePurpose.REGISTER), clientIp);
        }
        enforceEmailCodeRateLimits(clientIp);
        String normalizedTarget = target.toLowerCase(Locale.ROOT);
        String registerPurpose = EmailCodePurpose.REGISTER.name().toLowerCase(Locale.ROOT);
        Duration codeTtl = Duration.ofMinutes(authProperties.getRegisterCodeTtlMinutes());
        Duration cooldownTtl = Duration.ofSeconds(authProperties.getRegisterCodeCooldownSeconds());
        if (!authStore.tryAcquireCodeCooldown(registerPurpose, normalizedTarget, cooldownTtl)) {
            throw new IllegalArgumentException(AuthConstant.ERROR_CODE_COOLDOWN.getValue());
        }
        String code = String.format(AuthConstant.SIX_DIGIT_FORMAT, secureRandom.nextInt(1_000_000));
        authStore.saveCode(registerPurpose, normalizedTarget, code, codeTtl, Duration.ZERO);
        return new RegisterCodeResponse(
                normalizedTarget,
                codeTtl.toSeconds(),
                authProperties.isExposeDevCode() ? code : null
        );
    }

    /**
     * 注册新普通用户（兼容单参调用）。
     *
     * @param request 注册请求
     * @return 认证响应对象
     */
    public AuthResponse register(RegisterRequest request) {
        return register(request, AiGuardConstant.SOURCE_INTERNAL);
    }

    /**
     * 注册新普通用户（{@link UserRole#USER}），使用带持有者令牌的 Redis 分布式锁防并发重名注册。
     *
     * @param request  注册请求
     * @param clientIp 客户端 IP
     * @return 包含 Bearer 令牌与用户信息的认证响应
     */
    public AuthResponse register(RegisterRequest request, String clientIp) {
        if (request == null) {
            throw new IllegalArgumentException(AuthConstant.ERROR_REGISTER_BODY_NULL.getValue());
        }
        enforceRegisterRateLimit(clientIp);
        String username = trimToNull(request.username());
        if (username == null || !USERNAME_PATTERN.matcher(username).matches()) {
            throw new IllegalArgumentException(AuthConstant.ERROR_USERNAME_INVALID.getValue());
        }
        String password = request.password();
        if (password == null
                || password.length() < AuthConstant.PASSWORD_MIN_LEN
                || password.length() > AuthConstant.PASSWORD_MAX_LEN) {
            throw new IllegalArgumentException(AuthConstant.ERROR_PASSWORD_LENGTH.getValue());
        }
        String email = trimToNull(request.email());
        if (email != null) {
            email = email.toLowerCase(Locale.ROOT);
            if (email.length() > AuthConstant.EMAIL_MAX_LEN) {
                throw new IllegalArgumentException(AuthConstant.ERROR_EMAIL_TOO_LONG.getValue());
            }
            if (!EMAIL_PATTERN.matcher(email).matches()) {
                throw new IllegalArgumentException(AuthConstant.ERROR_EMAIL_MALFORMED.getValue());
            }
        }
        String nickname = trimToNull(request.nickname());
        if (nickname != null && nickname.length() > AuthConstant.NICKNAME_MAX_LEN) {
            throw new IllegalArgumentException(AuthConstant.ERROR_NICKNAME_TOO_LONG.getValue());
        }
        assertRegistrationNamesAllowed(username, nickname);
        String verifyCode = trimToNull(request.verifyCode());
        if (email != null && verifyCode == null) {
            throw new IllegalArgumentException(AuthConstant.ERROR_EMAIL_VERIFY_CODE_REQUIRED.getValue());
        }
        if (authProperties.isRequireRegisterCode() && verifyCode == null) {
            throw new IllegalArgumentException(AuthConstant.ERROR_VERIFY_CODE_REQUIRED.getValue());
        }

        String lockToken = authStore.tryAcquireRegisterLockToken(
                username,
                Duration.ofSeconds(AuthConstant.REGISTER_LOCK_SECONDS)
        );
        if (lockToken == null) {
            throw new IllegalArgumentException(AuthConstant.ERROR_REGISTER_IN_PROGRESS.getValue());
        }
        try {
            Long usernameCount = userMapper.selectCount(
                    new LambdaQueryWrapper<UserEntity>()
                            .apply("LOWER(username) = {0}", username.toLowerCase(Locale.ROOT))
            );
            if (usernameCount != null && usernameCount > 0) {
                throw new IllegalArgumentException(AuthConstant.ERROR_USERNAME_EXISTS.getValue().formatted(username));
            }
            if (email != null) {
                Long emailCount = userMapper.selectCount(
                        new LambdaQueryWrapper<UserEntity>().eq(UserEntity::getEmail, email)
                );
                if (emailCount != null && emailCount > 0) {
                    throw new IllegalArgumentException(AuthConstant.ERROR_EMAIL_REGISTERED.getValue().formatted(email));
                }
            }
            if (verifyCode != null) {
                String codeTarget = email != null ? email : username;
                boolean matched = authStore.verifyAndConsumeRegisterCode(codeTarget, verifyCode)
                        || (email == null && authStore.verifyAndConsumeRegisterCode(username, verifyCode));
                if (!matched) {
                    throw new IllegalArgumentException(AuthConstant.ERROR_REGISTER_CODE_INVALID.getValue());
                }
            }

            UserEntity user = new UserEntity();
            user.setUsername(username);
            user.setEmail(email);
            user.setPasswordHash(passwordEncoder.encode(password));
            user.setNickname(nickname != null ? nickname : username);
            user.setRole(UserRole.USER);
            user.setStatus(UserStatus.ACTIVE);
            user.setLastLoginAt(LocalDateTime.now());
            userMapper.insert(user);

            return issueAuthResponse(user);
        } finally {
            authStore.releaseRegisterLock(username, lockToken);
        }
    }

    /**
     * 执行登录校验（含 Redis 连续输错锁定防爆破），成功后写入 Redis 会话令牌。
     *
     * @param request 登录请求
     * @return 包含 Bearer 令牌与用户信息的认证响应
     */
    public AuthResponse login(LoginRequest request) {
        if (request == null || trimToNull(request.username()) == null || request.password() == null) {
            throw new IllegalArgumentException(AuthConstant.ERROR_LOGIN_PARAMS_BLANK.getValue());
        }
        String account = request.username().trim();
        String lockKey = account.toLowerCase(Locale.ROOT);
        UserEntity user = userMapper.selectOne(
                new LambdaQueryWrapper<UserEntity>()
                        .apply("LOWER(username) = {0}", lockKey)
                        .or()
                        .eq(UserEntity::getEmail, lockKey)
        );
        String canonicalKey = user != null ? AuthConstant.LOCK_USER_ID_PREFIX + user.getId() : null;
        ensureNotLocked(lockKey, canonicalKey);

        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            int maxFailures = authProperties.getMaxLoginFailures();
            Duration lockDuration = Duration.ofMinutes(authProperties.getLoginLockMinutes());
            int count = authStore.recordLoginFailure(
                    canonicalKey != null ? canonicalKey : lockKey,
                    maxFailures,
                    lockDuration,
                    lockDuration
            );
            if (count >= maxFailures) {
                throw new IllegalArgumentException(
                        AuthConstant.ERROR_LOGIN_LOCKED_LIMIT.getValue().formatted(authProperties.getLoginLockMinutes())
                );
            }
            throw new IllegalArgumentException(
                    AuthConstant.ERROR_BAD_CREDENTIALS.getValue().formatted(maxFailures - count)
            );
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalArgumentException(AuthConstant.ERROR_ACCOUNT_DISABLED.getValue());
        }

        authStore.clearLoginFailures(lockKey);
        if (canonicalKey != null) {
            authStore.clearLoginFailures(canonicalKey);
        }
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);
        return issueAuthResponse(user);
    }

    /**
     * 通过邮箱 + Redis 验证码登录（与密码登录共享同一用户防爆破锁定窗口）。
     *
     * @param request 邮箱验证码登录请求
     * @return 包含 Bearer 令牌与用户信息的认证响应
     */
    public AuthResponse loginByEmailCode(EmailLoginRequest request) {
        String email = request != null ? trimToNull(request.email()) : null;
        String code = request != null ? trimToNull(request.code()) : null;
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new IllegalArgumentException(AuthConstant.ERROR_INVALID_EMAIL.getValue());
        }
        if (code == null) {
            throw new IllegalArgumentException(AuthConstant.ERROR_LOGIN_EMAIL_CODE_BLANK.getValue());
        }
        String normalizedEmail = email.toLowerCase(Locale.ROOT);
        UserEntity user = userMapper.selectOne(
                new LambdaQueryWrapper<UserEntity>().eq(UserEntity::getEmail, normalizedEmail)
        );
        String canonicalKey = user != null ? AuthConstant.LOCK_USER_ID_PREFIX + user.getId() : null;
        ensureNotLocked(normalizedEmail, canonicalKey);

        if (!authStore.verifyAndConsumeCode(EmailCodePurpose.LOGIN.name().toLowerCase(Locale.ROOT), normalizedEmail, code)) {
            int maxFailures = authProperties.getMaxLoginFailures();
            Duration lockDuration = Duration.ofMinutes(authProperties.getLoginLockMinutes());
            int count = authStore.recordLoginFailure(
                    canonicalKey != null ? canonicalKey : normalizedEmail,
                    maxFailures,
                    lockDuration,
                    lockDuration
            );
            if (count >= maxFailures) {
                throw new IllegalArgumentException(
                        AuthConstant.ERROR_LOGIN_LOCKED_LIMIT.getValue().formatted(authProperties.getLoginLockMinutes())
                );
            }
            throw new IllegalArgumentException(AuthConstant.ERROR_EMAIL_CODE_INVALID.getValue());
        }

        if (user == null) {
            throw new IllegalArgumentException(
                    AuthConstant.ERROR_EMAIL_NOT_REGISTERED.getValue().formatted(normalizedEmail)
            );
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalArgumentException(AuthConstant.ERROR_ACCOUNT_DISABLED.getValue());
        }

        authStore.clearLoginFailures(normalizedEmail);
        if (canonicalKey != null) {
            authStore.clearLoginFailures(canonicalKey);
        }
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);
        return issueAuthResponse(user);
    }

    /**
     * 注销当前登录令牌。
     *
     * @param token 当前请求携带的 Bearer 令牌
     */
    public void logout(String token) {
        authStore.revokeToken(token);
    }

    /**
     * 获取当前已登录用户的完整资料视图。
     *
     * @param userId 数据库用户主键 ID
     * @return 用户资料视图
     */
    public UserProfileView getCurrentUser(Long userId) {
        UserEntity user = userMapper.selectById(userId);
        if (user == null) {
            throw new IllegalArgumentException(AuthConstant.ERROR_USER_NOT_FOUND.getValue());
        }
        return toProfileView(user);
    }

    /**
     * 将实体转换为不含密码哈希的用户视图。
     *
     * @param user 用户实体
     * @return 用户资料视图
     */
    public static UserProfileView toProfileView(UserEntity user) {
        return new UserProfileView(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getNickname(),
                user.getAvatarUrl(),
                user.getRole() != null ? user.getRole() : UserRole.USER,
                user.getStatus(),
                user.getLastLoginAt(),
                user.getCreatedAt()
        );
    }

    /**
     * 为认证通过的用户生成随机令牌并写入认证存储。
     *
     * @param user 数据库用户实体
     * @return 认证响应对象
     */
    private AuthResponse issueAuthResponse(UserEntity user) {
        String token = UUID.randomUUID().toString().replace("-", "");
        Duration ttl = Duration.ofHours(authProperties.getTokenTtlHours());
        UserRole role = user.getRole() != null ? user.getRole() : UserRole.USER;
        authStore.saveToken(token, new AuthenticatedUser(user.getId(), user.getUsername(), role), ttl);
        return new AuthResponse(token, AuthConstant.TOKEN_TYPE_BEARER, ttl.toSeconds(), toProfileView(user));
    }

    /**
     * 检查主账号键与标准化用户主键锁均未处于登录锁定状态。
     *
     * @param inputKey     用户输入账号或邮箱键
     * @param canonicalKey 用户主键锁定键（可为空）
     */
    private void ensureNotLocked(String inputKey, String canonicalKey) {
        boolean inputLocked = authStore.isLoginLocked(inputKey);
        boolean canonicalLocked = canonicalKey != null && authStore.isLoginLocked(canonicalKey);
        if (inputLocked || canonicalLocked) {
            long remain = Math.max(
                    inputLocked ? authStore.getLoginLockRemainingSeconds(inputKey) : 0L,
                    canonicalLocked ? authStore.getLoginLockRemainingSeconds(canonicalKey) : 0L
            );
            throw new IllegalArgumentException(
                    AuthConstant.ERROR_LOGIN_LOCKED_REMAIN.getValue().formatted(Math.max(remain, 1))
            );
        }
    }

    /**
     * 校验发送邮箱验证码的 IP 级与全站级小时频次上限。
     *
     * @param clientIp 客户端 IP
     */
    private void enforceEmailCodeRateLimits(String clientIp) {
        String hourBucket = LocalDateTime.now().format(DateTimeFormatter.ofPattern(AiGuardConstant.HOUR_BUCKET_PATTERN));
        String ipKey = "email:ip:" + normalizeIp(clientIp) + ":" + hourBucket;
        long ipCount = authStore.incrementRateCounter(ipKey, Duration.ofHours(2));
        if (ipCount > authProperties.getEmailCodeIpLimitPerHour()) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    AuthConstant.ERROR_TOO_MANY_AUTH_REQUESTS.getValue()
            );
        }
        String globalKey = "email:global:" + hourBucket;
        long globalCount = authStore.incrementRateCounter(globalKey, Duration.ofHours(2));
        if (globalCount > authProperties.getEmailCodeGlobalLimitPerHour()) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    AuthConstant.ERROR_TOO_MANY_AUTH_REQUESTS.getValue()
            );
        }
    }

    /**
     * 校验单 IP 每小时注册提交频次上限，防范批量注册刷号绕过单用户 AI 频控。
     *
     * @param clientIp 客户端 IP
     */
    private void enforceRegisterRateLimit(String clientIp) {
        String hourBucket = LocalDateTime.now().format(DateTimeFormatter.ofPattern(AiGuardConstant.HOUR_BUCKET_PATTERN));
        String regKey = "reg:ip:" + normalizeIp(clientIp) + ":" + hourBucket;
        long regCount = authStore.incrementRateCounter(regKey, Duration.ofHours(2));
        if (regCount > authProperties.getRegisterIpLimitPerHour()) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    AuthConstant.ERROR_TOO_MANY_AUTH_REQUESTS.getValue()
            );
        }
    }

    /**
     * 标准化来源 IP，用于限流桶键拼接。
     *
     * @param clientIp 原始 IP
     * @return 去空白后的 IP 或默认占位符
     */
    private String normalizeIp(String clientIp) {
        String trimmed = trimToNull(clientIp);
        return trimmed != null ? trimmed : AiGuardConstant.UNKNOWN_VALUE;
    }

    /**
     * 校验注册用户名与昵称是否命中系统保留词、管理员身份标识或额外配置的禁用词（不校验邮箱）。
     *
     * @param username 注册用户名
     * @param nickname 注册昵称（可为 {@code null}）
     */
    private void assertRegistrationNamesAllowed(String username, String nickname) {
        List<UserEntity> admins = userMapper.selectList(
                new LambdaQueryWrapper<UserEntity>().eq(UserEntity::getRole, UserRole.ADMIN)
        );
        validateCandidateName(username, admins);
        if (nickname != null) {
            validateCandidateName(nickname, admins);
        }
    }

    /**
     * 对单个候选用户名或昵称执行保留词、管理标识与现存管理员名称碰撞检测。
     *
     * @param candidate 待校验名称
     * @param admins    当前系统管理员列表
     */
    private void validateCandidateName(String candidate, List<UserEntity> admins) {
        String normalized = normalizeForReservedCheck(candidate);
        if (normalized.isEmpty()) {
            return;
        }
        String strippedDigits = normalized.replaceAll("\\d+$", "");

        for (String keyword : AuthConstant.RESERVED_NAME_KEYWORDS) {
            if (normalized.contains(keyword)) {
                throw new IllegalArgumentException(AuthConstant.ERROR_NAME_UNAVAILABLE.getValue());
            }
        }
        if (AuthConstant.RESERVED_EXACT_NAMES.contains(normalized)
                || (!strippedDigits.isEmpty() && AuthConstant.RESERVED_EXACT_NAMES.contains(strippedDigits))) {
            throw new IllegalArgumentException(AuthConstant.ERROR_NAME_UNAVAILABLE.getValue());
        }
        List<String> extraReserved = authProperties.getReservedNames();
        if (extraReserved != null) {
            for (String item : extraReserved) {
                String reservedNorm = normalizeForReservedCheck(item);
                if (reservedNorm.length() >= 2 && normalized.contains(reservedNorm)) {
                    throw new IllegalArgumentException(AuthConstant.ERROR_NAME_UNAVAILABLE.getValue());
                }
            }
        }
        if (admins != null) {
            for (UserEntity admin : admins) {
                String adminUsernameNorm = normalizeForReservedCheck(admin.getUsername());
                if (adminUsernameNorm.length() >= 2 && normalized.contains(adminUsernameNorm)) {
                    throw new IllegalArgumentException(AuthConstant.ERROR_NAME_UNAVAILABLE.getValue());
                }
                String adminNicknameNorm = normalizeForReservedCheck(admin.getNickname());
                if (adminNicknameNorm.length() >= 2
                        && (normalized.equals(adminNicknameNorm) || normalized.contains(adminNicknameNorm))) {
                    throw new IllegalArgumentException(AuthConstant.ERROR_NAME_UNAVAILABLE.getValue());
                }
            }
        }
    }

    /**
     * 标准化名称用于保留词与仿冒检测：去空白、转小写并移除常见连接符。
     *
     * @param raw 原始名称
     * @return 标准化后的名称字符串
     */
    private String normalizeForReservedCheck(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim().toLowerCase(Locale.ROOT).replaceAll("[\\s_\\-.]+", "");
    }

    /**
     * 去除字符串首尾空白，若为空白则返回 {@code null}。
     *
     * @param value 原始字符串
     * @return 处理后的字符串或 {@code null}
     */
    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
