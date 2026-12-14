package com.gyp.tarot.service;

import com.gyp.tarot.config.TarotMailProperties;
import com.gyp.tarot.enums.AiGuardConstant;
import com.gyp.tarot.enums.AuthConstant;
import com.gyp.tarot.enums.EmailCodePurpose;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * HTML 邮件验证码与安全告警发送服务，通过 SMTP（SSL 465）向用户及管理员投递邮件。
 */
@Service
public class EmailService {

    /**
     * 日志记录器。
     */
    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    /**
     * Spring Mail 发送器延迟提供器。
     */
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    /**
     * 邮件服务配置属性。
     */
    private final TarotMailProperties mailProperties;

    /**
     * 构造邮件服务实例。
     *
     * @param mailSenderProvider Spring Mail 发送器提供器
     * @param mailProperties     邮件配置属性
     */
    public EmailService(
            ObjectProvider<JavaMailSender> mailSenderProvider,
            TarotMailProperties mailProperties
    ) {
        this.mailSenderProvider = mailSenderProvider;
        this.mailProperties = mailProperties;
    }

    /**
     * 发送 HTML 格式的邮箱验证码邮件；当 {@code tarot.mail.enabled=false} 时仅记录日志跳过实际投递。
     *
     * @param toEmail    收件人邮箱地址
     * @param code       6 位数字验证码
     * @param purpose    验证码用途（注册 / 登录）
     * @param ttlMinutes 验证码有效分钟数
     */
    public void sendVerificationCode(
            String toEmail,
            String code,
            EmailCodePurpose purpose,
            long ttlMinutes
    ) {
        if (!mailProperties.isEnabled()) {
            log.info("邮件发送开关已关闭，跳过发送 {} 验证码邮件至 {}", purpose.name(), toEmail);
            return;
        }
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            throw new IllegalStateException(AuthConstant.ERROR_MAIL_NOT_INITIALIZED.getValue());
        }
        String from = mailProperties.getFrom() == null ? "" : mailProperties.getFrom().trim();
        if (from.isEmpty()) {
            throw new IllegalStateException(AuthConstant.ERROR_MAIL_FROM_BLANK.getValue());
        }

        String subject = AuthConstant.MAIL_VERIFY_SUBJECT_FORMAT.getValue().formatted(purpose.getDisplayName());
        String html = buildVerificationEmailHtml(code, purpose, ttlMinutes);

        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
            helper.setFrom(new InternetAddress(from, mailProperties.getFromName(), StandardCharsets.UTF_8.name()));
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(mimeMessage);
            log.info("已向 {} 发送 {} 验证码邮件", toEmail, purpose.name());
        } catch (MessagingException | MailException | UnsupportedEncodingException ex) {
            log.error("发送验证码邮件至 {} 失败: {}", toEmail, ex.getMessage(), ex);
            throw new IllegalStateException(AuthConstant.ERROR_MAIL_SEND_FAILED.getValue(), ex);
        }
    }

    /**
     * 发送 AI 接口异常高频或 Token 突增安全告警邮件；当 {@code tarot.mail.enabled=false} 时仅记录日志。
     *
     * @param toEmail   管理员告警接收邮箱
     * @param alertType 告警类型（如 HIGH_FREQUENCY / TOKEN_SPIKE）
     * @param title     告警标题
     * @param details   告警指标明细键值对
     */
    public void sendAiAlertEmail(
            String toEmail,
            String alertType,
            String title,
            Map<String, String> details
    ) {
        if (toEmail == null || toEmail.isBlank()) {
            return;
        }
        if (!mailProperties.isEnabled()) {
            log.info("邮件发送开关已关闭，跳过发送 AI 安全告警邮件 [{}] 至 {}，详情={}", alertType, toEmail, details);
            return;
        }
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null) {
            log.warn("邮件服务未初始化，无法发送 AI 安全告警邮件至 {}", toEmail);
            return;
        }
        String from = mailProperties.getFrom() == null ? "" : mailProperties.getFrom().trim();
        if (from.isEmpty()) {
            log.warn("发件人邮箱未配置（tarot.mail.from），无法发送 AI 安全告警邮件");
            return;
        }

        String subject = AiGuardConstant.ALERT_MAIL_SUBJECT_PREFIX.getValue() + title;
        String html = buildAiAlertEmailHtml(alertType, title, details);
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());
            helper.setFrom(new InternetAddress(from, mailProperties.getFromName(), StandardCharsets.UTF_8.name()));
            helper.setTo(toEmail.trim());
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(mimeMessage);
            log.warn("已向 {} 发送 AI 安全告警邮件 [{}]: {}", toEmail, alertType, title);
        } catch (MessagingException | MailException | UnsupportedEncodingException ex) {
            log.error("发送 AI 安全告警邮件至 {} 失败: {}", toEmail, ex.getMessage(), ex);
        }
    }

    /**
     * 构建 AI 频率或 Token 异常告警 HTML 邮件正文。
     *
     * @param alertType 告警类型编码
     * @param title     告警标题
     * @param details   告警指标键值对
     * @return 渲染完成的安全告警 HTML 正文
     */
    public String buildAiAlertEmailHtml(String alertType, String title, Map<String, String> details) {
        StringBuilder rows = new StringBuilder();
        if (details != null) {
            for (Map.Entry<String, String> entry : details.entrySet()) {
                rows.append("<tr>")
                        .append("<td style=\"padding:10px 12px;border-bottom:1px solid #2b305c;color:#b8bfe0;width:36%;font-size:13px;\">")
                        .append(escapeHtml(entry.getKey()))
                        .append("</td>")
                        .append("<td style=\"padding:10px 12px;border-bottom:1px solid #2b305c;color:#f5e6c4;font-size:13px;font-weight:600;word-break:break-all;\">")
                        .append(escapeHtml(entry.getValue()))
                        .append("</td>")
                        .append("</tr>");
            }
        }
        String nowStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern(AiGuardConstant.DATETIME_PATTERN));
        return AiGuardConstant.ALERT_MAIL_HTML_TEMPLATE.getValue().formatted(
                escapeHtml(title),
                escapeHtml(alertType),
                escapeHtml(title),
                rows.toString(),
                escapeHtml(nowStr)
        );
    }

    /**
     * 构建兼容 QQ 邮箱与 163 邮箱的内联样式 HTML 验证码邮件正文。
     *
     * @param code       6 位数字验证码
     * @param purpose    业务用途
     * @param ttlMinutes 有效分钟数
     * @return HTML 邮件字符串
     */
    public String buildVerificationEmailHtml(String code, EmailCodePurpose purpose, long ttlMinutes) {
        String actionTitle = purpose == EmailCodePurpose.LOGIN
                ? AuthConstant.MAIL_TITLE_LOGIN.getValue()
                : AuthConstant.MAIL_TITLE_REGISTER.getValue();
        String actionDesc = purpose == EmailCodePurpose.LOGIN
                ? AuthConstant.MAIL_DESC_LOGIN.getValue()
                : AuthConstant.MAIL_DESC_REGISTER.getValue();

        return AuthConstant.MAIL_VERIFY_HTML_TEMPLATE.getValue()
                .formatted(actionTitle, actionTitle, actionDesc, code, ttlMinutes);
    }

    /**
     * 对动态文本执行 HTML 实体转义以防止邮件正文注入。
     *
     * @param raw 原始文本
     * @return 转义后的安全字符串
     */
    private String escapeHtml(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
