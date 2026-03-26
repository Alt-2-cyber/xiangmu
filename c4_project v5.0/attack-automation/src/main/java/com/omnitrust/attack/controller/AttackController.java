package com.omnitrust.attack.controller;

import com.omnitrust.attack.common.ApiResponse;
import com.omnitrust.attack.service.AttackReportService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/attacks")
@RequiredArgsConstructor
public class AttackController {

    private final AttackReportService attackReportService;

    @GetMapping("/reports")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getReports(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status) {

        return ResponseEntity.ok(ApiResponse.ok(attackReportService.getReports(page, size, status)));
    }

    @GetMapping("/reports/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getReportDetail(@PathVariable String id) {
        return attackReportService.getReportDetail(id)
                .map(report -> ResponseEntity.ok(ApiResponse.ok(report)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/trigger")
    public ResponseEntity<ApiResponse<Map<String, Object>>> trigger(@RequestBody TriggerRequest req) {
        Map<String, Object> result = attackReportService.createReport(req.getName(), req.getType());
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @PostMapping("/reports/{id}/stop")
    public ResponseEntity<ApiResponse<Void>> stop(@PathVariable String id) {
        boolean ok = attackReportService.stop(id);
        if (!ok) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @GetMapping("/reports/{id}/progress")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getProgress(@PathVariable String id) {
        return attackReportService.getProgress(id)
                .map(progress -> ResponseEntity.ok(ApiResponse.ok(progress)))
                .orElse(ResponseEntity.notFound().build());
    }

    @Data
    public static class TriggerRequest {
        private String name;
        private String type;
        private List<String> targets;
    }
}
