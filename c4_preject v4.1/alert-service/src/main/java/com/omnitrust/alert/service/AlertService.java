package com.omnitrust.alert.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.omnitrust.alert.dto.AlertMessage;
import com.omnitrust.alert.model.*;
import com.omnitrust.alert.repository.AlertRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 告警服务
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class AlertService {

    private final AlertRepository alertRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final RedisTemplate<String, Object> redisTemplate;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @Value("${alert.aggregation.window-seconds:300}")
    private int aggregationWindowSeconds;

    @Value("${alert.threshold.high:0.8}")
    private double highThreshold;

    @Value("${alert.threshold.medium:0.5}")
    private double mediumThreshold;

    /**
     * 处理推理结果
     */
    public void processInferenceResult(Map<String, Object> result) {
        try {
            String eventId = (String) result.get("eventId");
            String attackType = (String) result.get("attackType");
            Double confidence = (Double) result.get("confidence");
            String sourceIp = (String) result.get("sourceIp");

            // 过滤低风险事件
            if (confidence < mediumThreshold) {
                log.debug("Low risk event ignored: eventId={}, confidence={}", eventId, confidence);
                return;
            }

            // 确定告警等级
            AlertLevel level = determineAlertLevel(confidence);

            // 创建告警
            Alert alert = Alert.builder()
                    .level(level)
                    .title(buildTitle(attackType, level))
                    .message(buildMessage(result))
                    .sourceIp(sourceIp)
                    .attackType(attackType)
                    .confidence(confidence)
                    .eventId(eventId)
                    .build();

            // 告警聚合
            String aggregationKey = buildAggregationKey(attackType, sourceIp);
            alert.setAggregationKey(aggregationKey);

            if (shouldAggregate(aggregationKey)) {
                // 更新聚合计数并落库到最近告警
                int count = incrementAggregationCount(aggregationKey);
                alertRepository.findFirstByAggregationKeyOrderByCreatedAtDesc(aggregationKey).ifPresent(a -> {
                    Integer current = a.getAggregationCount() == null ? 1 : a.getAggregationCount();
                    a.setAggregationCount(Math.max(current, count));
                    alertRepository.save(a);
                });
                log.info("Alert aggregated: key={}, attackType={}", aggregationKey, attackType);
                return;
            }

            // 保存告警
            Alert saved = alertRepository.save(alert);

            // WebSocket 推送
            pushToWebSocket(saved);

            // 发送通知
            notificationService.sendNotification(saved);

            // 设置聚合标记
            setAggregationMark(aggregationKey);

            log.info("Alert created: id={}, level={}, attackType={}", 
                    saved.getId(), saved.getLevel(), saved.getAttackType());

        } catch (Exception e) {
            log.error("Failed to process inference result", e);
        }
    }

    /**
     * 确定告警等级
     */
    private AlertLevel determineAlertLevel(double confidence) {
        if (confidence >= highThreshold) {
            return AlertLevel.HIGH;
        } else if (confidence >= mediumThreshold) {
            return AlertLevel.MEDIUM;
        } else {
            return AlertLevel.LOW;
        }
    }

    /**
     * 构建标题
     */
    private String buildTitle(String attackType, AlertLevel level) {
        return String.format("[%s] %s 攻击检测", level.name(), attackType);
    }

    /**
     * 构建消息
     */
    private String buildMessage(Map<String, Object> result) {
        return String.format("检测到 %s 攻击，置信度: %.2f，来源: %s",
                result.get("attackType"),
                result.get("confidence"),
                result.get("sourceIp"));
    }

    /**
     * 构建聚合键
     */
    private String buildAggregationKey(String attackType, String sourceIp) {
        return String.format("alert:%s:%s", attackType, sourceIp);
    }

    /**
     * 是否应该聚合
     */
    private boolean shouldAggregate(String aggregationKey) {
        String key = "aggregation:" + aggregationKey;
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    /**
     * 设置聚合标记
     */
    private void setAggregationMark(String aggregationKey) {
        String key = "aggregation:" + aggregationKey;
        redisTemplate.opsForValue().set(key, true, 
                aggregationWindowSeconds, TimeUnit.SECONDS);
    }

    /**
     * 增加聚合计数
     */
    private int incrementAggregationCount(String aggregationKey) {
        String key = "aggregation:count:" + aggregationKey;
        Long count = redisTemplate.opsForValue().increment(key);
        redisTemplate.expire(key, aggregationWindowSeconds, TimeUnit.SECONDS);
        return count == null ? 1 : count.intValue();
    }

    /**
     * WebSocket 推送
     */
    private void pushToWebSocket(Alert alert) {
        pushToWebSocket(alert, false, "");
    }

    private void pushToWebSocket(Alert alert, boolean aggregated, String traceId) {
        try {
            AlertMessage message = AlertMessage.builder()
                    .id(alert.getId())
                    .level(alert.getLevel() == null ? "low" : alert.getLevel().name().toLowerCase())
                    .title(alert.getTitle())
                    .message(alert.getMessage())
                    .source(alert.getSourceIp())
                    .status(mapStatus(alert.getStatus()))
                    .timestamp(alert.getCreatedAt() == null ? "" : alert.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")))
                    .attackType(alert.getAttackType())
                    .confidence(alert.getConfidence())
                    .aggregationCount(alert.getAggregationCount())
                    .eventId(alert.getEventId())
                    .traceId(traceId)
                    .aggregated(aggregated)
                    .build();

            messagingTemplate.convertAndSend("/topic/alerts", message);
            alert.setWsSent(true);
            log.debug("Alert pushed to WebSocket: id={}", alert.getId());
        } catch (Exception e) {
            log.error("Failed to push alert to WebSocket", e);
        }
    }

    /**
     * 查询告警
     */
    public List<Alert> getAlerts(AlertLevel level, int limit) {
        if (level != null) {
            return alertRepository.findByLevelOrderByCreatedAtDesc(level);
        }
        return alertRepository.findTop100ByOrderByCreatedAtDesc();
    }

    /**
     * 确认告警
     */
    public Alert acknowledge(String alertId, String userId) {
        Alert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new IllegalArgumentException("Alert not found"));

        alert.setStatus(AlertStatus.ACKNOWLEDGED);
        alert.setAcknowledgedAt(LocalDateTime.now());
        alert.setAcknowledgedBy(userId);

        return alertRepository.save(alert);
    }

    /**
     * 获取统计信息
     */
    public Map<String, Object> getStatistics() {
        long total = alertRepository.count();
        long high = alertRepository.countByLevel(AlertLevel.HIGH);
        long medium = alertRepository.countByLevel(AlertLevel.MEDIUM);
        long low = alertRepository.countByLevel(AlertLevel.LOW);

        return Map.of(
                "total", total,
                "high", high,
                "medium", medium,
                "low", low
        );
    }

    private String mapStatus(AlertStatus status) {
        if (status == null) return "pending";
        return switch (status) {
            case NEW -> "pending";
            case ACKNOWLEDGED -> "processing";
            case RESOLVED, IGNORED -> "resolved";
        };
    }
}
