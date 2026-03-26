package com.omnitrust.alert.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AlertMessage {
    private String id;
    private String level;
    private String title;
    private String message;
    private String source;
    private String status;
    private String timestamp;
    private String attackType;
    private Double confidence;
    private Integer aggregationCount;
    private String eventId;
    private String traceId;
    private boolean aggregated;
}
