package com.omnitrust.policy.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

/**
 * 安全事件（用于决策）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SecurityEvent {

    private String eventId;
    private String eventType;
    private Instant timestamp;
    private String sourceIp;
    private String sourceId;
    private String userId;
    private String method;
    private String uri;
    private String attackType;
    private Double confidence;
    private Map<String, Object> features;
    private Map<String, String> headers;
    private String body;
}
