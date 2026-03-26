package com.omnitrust.collector.service;

import com.omnitrust.collector.config.CollectorProperties;
import com.omnitrust.collector.grpc.CollectRequest;
import com.omnitrust.collector.grpc.PayloadChunk;
import com.omnitrust.collector.grpc.RequestMetadata;
import com.omnitrust.collector.model.SecurityEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 数据标准化服务
 * 
 * 负责将原始请求数据转换为标准化的SecurityEvent
 *
 * @author OmniTrust Team
 * @version 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataNormalizer {

    private final CollectorProperties properties;

    /**
     * 标准化请求数据
     *
     * @param request 采集请求
     * @return 标准化后的安全事件
     */
    public SecurityEvent normalize(CollectRequest request) {
        long startTime = System.currentTimeMillis();
        
        RequestMetadata metadata = request.getMetadata();
        
        // 生成事件ID
        String eventId = UUID.randomUUID().toString();
        
        // 脱敏请求头
        Map<String, String> sanitizedHeaders = sanitizeHeaders(metadata.getHeadersMap());
        
        // 提取并脱敏请求体
        String body = extractAndSanitizeBody(request.getPayloadChunksList());
        
        // 计算载荷哈希
        String payloadHash = calculatePayloadHash(body);
        
        // 构建安全事件
        SecurityEvent event = SecurityEvent.builder()
                .eventId(eventId)
                .eventType(SecurityEvent.EventType.HTTP_REQUEST)
                .timestamp(Instant.ofEpochMilli(request.getTimestamp()))
                .sourceType(request.getSourceType().name())
                .sourceId(request.getSourceId())
                .method(metadata.getMethod())
                .uri(metadata.getUri())
                .protocol(metadata.getProtocol())
                .headers(sanitizedHeaders)
                .body(body)
                .sourceIp(metadata.getSourceIp())
                .sourcePort(metadata.getSourcePort())
                .destinationIp(metadata.getDestinationIp())
                .destinationPort(metadata.getDestinationPort())
                .userAgent(metadata.getUserAgent())
                .contentType(metadata.getContentType())
                .payloadSize((long) body.length())
                .payloadHash(payloadHash)
                .traceId(metadata.getTraceId())
                .spanId(metadata.getSpanId())
                .collectorNode(getCollectorNode())
                .processingLatency(System.currentTimeMillis() - startTime)
                .build();
        
        log.debug("Normalized event: eventId={}, uri={}, sourceIp={}", 
            eventId, metadata.getUri(), metadata.getSourceIp());
        
        return event;
    }

    /**
     * 脱敏请求头
     */
    private Map<String, String> sanitizeHeaders(Map<String, String> headers) {
        if (!properties.getSensitive().isEnabled()) {
            return new HashMap<>(headers);
        }
        
        Map<String, String> sanitized = new HashMap<>();
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            String key = entry.getKey().toLowerCase();
            if (properties.getSensitive().getSensitiveHeaders().contains(key)) {
                sanitized.put(entry.getKey(), properties.getSensitive().getMaskChar());
            } else {
                sanitized.put(entry.getKey(), entry.getValue());
            }
        }
        return sanitized;
    }

    /**
     * 提取并脱敏请求体
     */
    private String extractAndSanitizeBody(java.util.List<PayloadChunk> chunks) {
        if (chunks == null || chunks.isEmpty()) {
            return "";
        }
        
        StringBuilder bodyBuilder = new StringBuilder();
        for (PayloadChunk chunk : chunks) {
            if (!chunk.getData().isEmpty()) {
                try {
                    String data = new String(chunk.getData().toByteArray(), StandardCharsets.UTF_8);
                    bodyBuilder.append(data);
                } catch (Exception e) {
                    log.warn("Failed to decode payload chunk: {}", e.getMessage());
                }
            }
        }
        
        String body = bodyBuilder.toString();
        
        // 截断过长的请求体
        int maxLength = properties.getSensitive().getMaxBodyLength();
        if (body.length() > maxLength) {
            body = body.substring(0, maxLength) + "...[TRUNCATED]";
        }
        
        return body;
    }

    /**
     * 计算载荷哈希
     */
    private String calculatePayloadHash(String payload) {
        if (payload == null || payload.isEmpty()) {
            return "";
        }
        
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            log.error("SHA-256 algorithm not available", e);
            return "";
        }
    }

    /**
     * 获取采集节点标识
     */
    private String getCollectorNode() {
        try {
            return java.net.InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "unknown";
        }
    }
}
