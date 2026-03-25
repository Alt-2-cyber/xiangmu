package com.omnitrust.gateway.controller;

import com.omnitrust.gateway.common.ApiResponse;
import com.omnitrust.gateway.util.JwtUtil;
import lombok.Data;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class PlatformController {

    @GetMapping("/dashboard/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboardStats() {
        Map<String, Object> stats = Map.of(
                "totalAttacks", 12580,
                "blockedAttacks", 11890,
                "blockRate", 94.6,
                "activeAlerts", 23,
                "activePolicies", 18,
                "attackTrend", List.of(),
                "alertDistribution", List.of(),
                "topAttackTypes", List.of()
        );
        return ResponseEntity.ok(ApiResponse.ok(stats));
    }

    @PostMapping("/auth/login")
    public ResponseEntity<ApiResponse<Map<String, Object>>> login(@RequestBody LoginRequest request) {
        String username = request.getUsername() == null ? "admin" : request.getUsername();
        String token = JwtUtil.generateToken(username, "admin", JwtUtil.DEFAULT_SECRET);

        Map<String, Object> user = Map.of(
                "id", "u-1",
                "username", username,
                "role", "admin"
        );

        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                "token", token,
                "user", user
        )));
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<ApiResponse<Void>> logout() {
        return ResponseEntity.ok(ApiResponse.ok(null));
    }

    @GetMapping("/auth/user")
    public ResponseEntity<ApiResponse<Map<String, Object>>> currentUser() {
        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                "id", "u-1",
                "username", "admin",
                "role", "admin"
        )));
    }

    @Data
    public static class LoginRequest {
        private String username;
        private String password;
    }
}
