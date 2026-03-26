package com.omnitrust.alert.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.omnitrust.alert.model.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

/**
 * 通知服务
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class NotificationService {

    private final JavaMailSender mailSender;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${alert.notification.email.enabled:false}")
    private boolean emailEnabled;

    @Value("${alert.notification.email.to:}")
    private String emailTo;

    @Value("${alert.notification.dingtalk.enabled:false}")
    private boolean dingtalkEnabled;

    @Value("${alert.notification.dingtalk.webhook:}")
    private String dingtalkWebhook;

    @Value("${alert.notification.wechat.enabled:false}")
    private boolean wechatEnabled;

    @Value("${alert.notification.wechat.webhook:}")
    private String wechatWebhook;

    /**
     * 发送通知
     */
    @Async
    public void sendNotification(Alert alert) {
        // 发送邮件
        if (emailEnabled) {
            sendEmail(alert);
        }

        // 发送钉钉通知
        if (dingtalkEnabled) {
            sendDingtalk(alert);
        }

        // 发送企业微信通知
        if (wechatEnabled) {
            sendWechat(alert);
        }
    }

    /**
     * 发送邮件
     */
    private void sendEmail(Alert alert) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(emailTo.split(","));
            message.setSubject("[OmniTrust] " + alert.getTitle());
            message.setText(buildEmailContent(alert));

            mailSender.send(message);
            log.info("Email sent for alert: id={}", alert.getId());
        } catch (Exception e) {
            log.error("Failed to send email for alert: id={}", alert.getId(), e);
        }
    }

    /**
     * 构建邮件内容
     */
    private String buildEmailContent(Alert alert) {
        return String.format("""
                告警通知
                
                等级: %s
                标题: %s
                内容: %s
                
                攻击类型: %s
                来源 IP: %s
                置信度: %.2f
                
                时间: %s
                
                请及时处理！
                """,
                alert.getLevel(),
                alert.getTitle(),
                alert.getMessage(),
                alert.getAttackType(),
                alert.getSourceIp(),
                alert.getConfidence(),
                alert.getCreatedAt()
        );
    }

    /**
     * 发送钉钉通知
     */
    private void sendDingtalk(Alert alert) {
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("msgtype", "markdown");

            Map<String, String> markdown = new HashMap<>();
            markdown.put("title", alert.getTitle());
            markdown.put("text", buildDingtalkContent(alert));
            message.put("markdown", markdown);

            restTemplate.postForEntity(dingtalkWebhook, message, String.class);
            log.info("Dingtalk notification sent for alert: id={}", alert.getId());
        } catch (Exception e) {
            log.error("Failed to send Dingtalk notification for alert: id={}", 
                    alert.getId(), e);
        }
    }

    /**
     * 构建钉钉内容
     */
    private String buildDingtalkContent(Alert alert) {
        return String.format("""
                ### %s
                
                **等级**: %s
                
                **攻击类型**: %s
                
                **来源 IP**: %s
                
                **置信度**: %.2f
                
                **时间**: %s
                
                请及时处理！
                """,
                alert.getTitle(),
                alert.getLevel(),
                alert.getAttackType(),
                alert.getSourceIp(),
                alert.getConfidence(),
                alert.getCreatedAt()
        );
    }

    /**
     * 发送企业微信通知
     */
    private void sendWechat(Alert alert) {
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("msgtype", "markdown");

            Map<String, String> markdown = new HashMap<>();
            markdown.put("content", buildWechatContent(alert));
            message.put("markdown", markdown);

            restTemplate.postForEntity(wechatWebhook, message, String.class);
            log.info("WeChat notification sent for alert: id={}", alert.getId());
        } catch (Exception e) {
            log.error("Failed to send WeChat notification for alert: id={}", 
                    alert.getId(), e);
        }
    }

    /**
     * 构建企业微信内容
     */
    private String buildWechatContent(Alert alert) {
        return String.format("""
                **%s**
                
                > 等级: %s
                > 攻击类型: %s
                > 来源 IP: %s
                > 置信度: %.2f
                > 时间: %s
                
                请及时处理！
                """,
                alert.getTitle(),
                alert.getLevel(),
                alert.getAttackType(),
                alert.getSourceIp(),
                alert.getConfidence(),
                alert.getCreatedAt()
        );
    }
}
