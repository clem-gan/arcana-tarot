package com.gyp.tarot.controller;

import com.gyp.tarot.enums.AgentConstant;
import com.gyp.tarot.enums.AiGuardConstant;
import com.gyp.tarot.enums.AuthConstant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Set;

/**
 * 全局 REST 异常处理切面，统一输出 JSON 格式错误信息。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 日志记录器。
     */
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 允许直接透传给客户端的安全业务状态错误文案白名单（屏蔽框架底层异常详情）。
     */
    private static final Set<String> SAFE_ILLEGAL_STATE_MESSAGES = Set.of(
            AuthConstant.ERROR_MAIL_NOT_INITIALIZED.getValue(),
            AuthConstant.ERROR_MAIL_FROM_BLANK.getValue(),
            AuthConstant.ERROR_MAIL_SEND_FAILED.getValue()
    );

    /**
     * 构造全局 REST 异常处理切面。
     */
    public GlobalExceptionHandler() {
    }

    /**
     * 捕获参数或业务校验异常，返回 HTTP 400。
     *
     * @param ex 参数校验异常
     * @return 统一错误响应映射
     */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleIllegalArgument(IllegalArgumentException ex) {
        return errorBody(ex.getMessage(), AiGuardConstant.ERROR_BAD_REQUEST.getValue());
    }

    /**
     * 捕获 JSON 反序列化或枚举/类型格式错误，返回 HTTP 400。
     *
     * @param ex 请求体反序列化异常
     * @return 统一错误响应映射
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleUnreadableBody(HttpMessageNotReadableException ex) {
        return errorBody(null, AiGuardConstant.ERROR_UNREADABLE_BODY.getValue());
    }

    /**
     * 捕获路径变量或查询参数类型转换失败异常，返回 HTTP 400。
     *
     * @param ex 参数类型不匹配异常
     * @return 统一错误响应映射
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return errorBody(null, AiGuardConstant.ERROR_PARAM_TYPE_MISMATCH.getValue().formatted(ex.getName()));
    }

    /**
     * 捕获缺失必填查询参数异常，返回 HTTP 400。
     *
     * @param ex 缺失必填参数异常
     * @return 统一错误响应映射
     */
    @ExceptionHandler(MissingServletRequestParameterException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleMissingParam(MissingServletRequestParameterException ex) {
        return errorBody(null, AiGuardConstant.ERROR_MISSING_PARAM.getValue().formatted(ex.getParameterName()));
    }

    /**
     * 捕获带状态码的业务异常（如 404 资源不存在），保持一致 JSON 错码输出。
     *
     * @param ex 状态码异常
     * @return 含状态码与统一错误信息的响应实体
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleResponseStatus(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode())
                .body(errorBody(ex.getReason(), AiGuardConstant.ERROR_STATUS_FAILED.getValue()));
    }

    /**
     * 捕获权限校验失败异常，返回 HTTP 403。
     *
     * @param ex 权限校验异常
     * @return 统一错误响应映射
     */
    @ExceptionHandler({AccessDeniedException.class, SecurityException.class})
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public Map<String, String> handleAccessDenied(RuntimeException ex) {
        return errorBody(ex.getMessage(), AiGuardConstant.ERROR_ACCESS_DENIED.getValue());
    }

    /**
     * 捕获系统状态异常（仅透传白名单中的安全邮件提示，隐藏底层异常堆栈与详情），返回 HTTP 500。
     *
     * @param ex 系统状态异常
     * @return 统一错误响应映射
     */
    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Map<String, String> handleIllegalState(IllegalStateException ex) {
        log.error("系统内部状态异常: {}", ex.getMessage(), ex);
        String msg = ex.getMessage();
        String safeMessage = (msg != null && SAFE_ILLEGAL_STATE_MESSAGES.contains(msg))
                ? msg
                : AiGuardConstant.ERROR_INTERNAL_STATE.getValue();
        return errorBody(safeMessage, AiGuardConstant.ERROR_INTERNAL_STATE.getValue());
    }

    /**
     * 兜底捕获未预期服务端异常，避免泄露内部实现或堆栈信息。
     *
     * @param ex 未预期异常
     * @return 统一脱敏错误响应映射
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Map<String, String> handleUnexpected(Exception ex) {
        log.error("未捕获的服务端异常: {}", ex.getMessage(), ex);
        return errorBody(null, AiGuardConstant.ERROR_INTERNAL_STATE.getValue());
    }

    /**
     * 构造包含 {@code error} 键的标准错误响应映射。
     *
     * @param message  异常自带描述
     * @param fallback 兜底错误提示
     * @return 标准错误响应映射
     */
    private Map<String, String> errorBody(String message, String fallback) {
        String resolved = (message == null || message.isBlank()) ? fallback : message;
        return Map.of(AgentConstant.FIELD_ERROR, resolved);
    }
}
