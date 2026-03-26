package com.omnitrust.collector.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 安全事件模型
 * 
 * 标准化后的安全事件，用于写入Kafka
 *
 * @author OmniTrust Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SecurityEvent {

    /**
     * 事件ID（UUID）
     */
    private String eventId;

    /**
     * 事件类型
     */
    private EventType eventType;

    /**
     * 事件时间戳
     */
    private Instant timestamp;

    /**
     * 采集源类型
     */
    private String sourceType;

    /**
     * 采集源标识
     */
    private String sourceId;

    /**
     * HTTP方法
     */
    private String method;

    /**
     * URI
     */
    private String uri;

    /**
     * 协议版本
     */
    private String protocol;

    /**
     * 请求头（脱敏后）
     */
    @Builder.Default
    private Map<String, String> headers = new HashMap<>();

    /**
     * 请求体（脱敏后，截断）
     */
    private String body;

    /**
     * 源IP
     */
    private String sourceIp;

    /**
     * 源端口
     */
    private Integer sourcePort;

    /**
     * 目标IP
     */
    private String destinationIp;

    /**
     * 目标端口
     */
    private Integer destinationPort;

    /**
     * 用户代理
     */
    private String userAgent;

    /**
     * 内容类型
     */
    private String contentType;

    /**
     * 载荷大小
     */
    private Long payloadSize;

    /**
     * 载荷哈希（SHA-256）
     */
    private String payloadHash;

    /**
     * 链路追踪ID
     */
    private String traceId;

    /**
     * Span ID
     */
    private String spanId;

    /**
     * 采集节点
     */
    private String collectorNode;

    /**
     * 处理延迟（毫秒）
     */
    private Long processingLatency;

    /**
     * 标签
     */
    @Builder.Default
    private Map<String, String> labels = new HashMap<>();

    /**
     * 多模态类型列表
     */
    @Builder.Default
    private List<String> modalities = List.of();

    /**
     * 事件类型枚举
     */
    public enum EventType {
        HTTP_REQUEST,
        HTTP_RESPONSE,
        NETWORK_FLOW,
        FILE_ACCESS,
        PROCESS_EVENT,
        DNS_QUERY,
        MULTIMODAL
    }
}
