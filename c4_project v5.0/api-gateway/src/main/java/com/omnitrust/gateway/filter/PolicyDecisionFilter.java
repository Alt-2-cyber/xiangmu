package com.omnitrust.gateway.filter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class PolicyDecisionFilter implements GlobalFilter, Ordered {

    private final ObjectMapper objectMapper;
    private final WebClient.Builder webClientBuilder;

    @Value("${policy.linkage.enabled:false}")
    private boolean policyLinkageEnabled;

    @Value("${policy.linkage.url:http://localhost:8082/api/v1/decisions}")
    private String decisionUrl;

    @Value("${policy.linkage.timeout-ms:1200}")
    private long timeoutMs;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!policyLinkageEnabled) {
            return chain.filter(exchange);
        }

        String path = exchange.getRequest().getPath().value();
        if (isBypassPath(path)) {
            return chain.filter(exchange);
        }

        Map<String, Object> event = buildEvent(exchange.getRequest());

        return webClientBuilder.build().post()
                .uri(decisionUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(event)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(java.time.Duration.ofMillis(timeoutMs))
                .flatMap(body -> {
                    try {
                        JsonNode root = objectMapper.readTree(body);
                        boolean allowed = root.path("data").asBoolean(true);
                        if (allowed) {
                            return chain.filter(exchange);
                        }
                        return reject(exchange, "blocked by policy decision");
                    } catch (Exception e) {
                        log.warn("Policy parse failed, fallback allow: {}", e.getMessage());
                        return chain.filter(exchange);
                    }
                })
                .onErrorResume(e -> {
                    log.warn("Policy decision unavailable, fallback allow: {}", e.getMessage());
                    return chain.filter(exchange);
                });
    }

    private boolean isBypassPath(String path) {
        return path.startsWith("/actuator")
                || path.startsWith("/api/v1/auth")
                || path.startsWith("/swagger-ui")
                || path.startsWith("/api-docs")
                || path.startsWith("/ws/");
    }

    private Map<String, Object> buildEvent(ServerHttpRequest request) {
        Map<String, Object> event = new HashMap<>();
        String eventId = "gw-" + UUID.randomUUID();

        event.put("eventId", eventId);
        event.put("eventType", "gateway_request");
        event.put("timestamp", Instant.now().toString());
        event.put("sourceIp", request.getRemoteAddress() != null
                ? request.getRemoteAddress().getAddress().getHostAddress()
                : "unknown");
        event.put("method", request.getMethod() == null ? "GET" : request.getMethod().name());
        event.put("uri", request.getPath().value());
        event.put("attackType", "unknown");
        event.put("confidence", 0.5);
        event.put("headers", request.getHeaders().toSingleValueMap());
        event.put("body", "");
        return event;
    }

    private Mono<Void> reject(ServerWebExchange exchange, String reason) {
        exchange.getResponse().setStatusCode(HttpStatus.FORBIDDEN);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = String.format("{\"code\":403,\"message\":\"%s\",\"data\":null,\"traceId\":\"%s\",\"timestamp\":%d}",
                reason, UUID.randomUUID(), System.currentTimeMillis());
        return exchange.getResponse().writeWith(Mono.just(
                exchange.getResponse().bufferFactory().wrap(body.getBytes())
        ));
    }

    @Override
    public int getOrder() {
        return -80;
    }
}
