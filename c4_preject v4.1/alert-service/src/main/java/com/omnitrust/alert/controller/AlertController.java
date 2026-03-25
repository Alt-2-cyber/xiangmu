package com.omnitrust.alert.controller;

import com.omnitrust.alert.common.ApiResponse;
import com.omnitrust.alert.model.Alert;
import com.omnitrust.alert.model.AlertLevel;
import com.omnitrust.alert.model.AlertStatus;
import com.omnitrust.alert.repository.AlertRepository;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/alerts")
@RequiredArgsConstructor
@Slf4j
public class AlertController {

    private final AlertRepository alertRepository;

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> getAlerts(
            @RequestParam(required = false) String level,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        List<Alert> all = alertRepository.findTop100ByOrderByCreatedAtDesc();

        List<Alert> filtered = all.stream()
                .filter(a -> level == null || level.isBlank() || mapLevel(a.getLevel()).equalsIgnoreCase(level))
                .filter(a -> status == null || status.isBlank() || mapStatus(a.getStatus()).equalsIgnoreCase(status))
                .sorted(Comparator.comparing(Alert::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        int from = Math.max(0, page * size);
        int to = Math.min(filtered.size(), from + size);
        List<Map<String, Object>> content = from >= filtered.size()
                ? List.of()
                : filtered.subList(from, to).stream().map(this::toView).collect(Collectors.toList());

        int total = filtered.size();
        int totalPages = size <= 0 ? 1 : (int) Math.ceil((double) total / size);

        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                "content", content,
                "totalElements", total,
                "totalPages", totalPages,
                "size", size,
                "number", page
        )));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDetail(@PathVariable String id) {
        return alertRepository.findById(id)
                .map(a -> ResponseEntity.ok(ApiResponse.ok(toView(a))))
                .orElse(ResponseEntity.notFound().build());
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updateStatus(@PathVariable String id, @RequestBody UpdateStatusRequest req) {
        return alertRepository.findById(id)
                .map(alert -> {
                    AlertStatus mapped = parseStatus(req.getStatus());
                    alert.setStatus(mapped);
                    Alert saved = alertRepository.save(alert);
                    return ResponseEntity.ok(ApiResponse.ok(toView(saved)));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/batch")
    public ResponseEntity<ApiResponse<Void>> batch(@RequestBody Map<String, Object> payload) {
        log.info("batch action payload={}", payload);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    private Map<String, Object> toView(Alert a) {
        String time = a.getCreatedAt() == null
                ? ""
                : a.getCreatedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        return Map.of(
                "id", nvl(a.getId()),
                "level", mapLevel(a.getLevel()),
                "title", nvl(a.getTitle()),
                "message", nvl(a.getMessage()),
                "source", nvl(a.getSourceIp()),
                "timestamp", time,
                "status", mapStatus(a.getStatus())
        );
    }

    private String mapLevel(AlertLevel level) {
        if (level == null) return "low";
        return level.name().toLowerCase(Locale.ROOT);
    }

    private String mapStatus(AlertStatus status) {
        if (status == null) return "pending";
        return switch (status) {
            case NEW -> "pending";
            case ACKNOWLEDGED -> "processing";
            case RESOLVED, IGNORED -> "resolved";
        };
    }

    private AlertStatus parseStatus(String status) {
        if (status == null) return AlertStatus.NEW;
        return switch (status.toLowerCase(Locale.ROOT)) {
            case "processing" -> AlertStatus.ACKNOWLEDGED;
            case "resolved" -> AlertStatus.RESOLVED;
            default -> AlertStatus.NEW;
        };
    }

    private String nvl(String v) {
        return v == null ? "" : v;
    }

    @Data
    public static class UpdateStatusRequest {
        private String status;
    }
}
