package com.omnitrust.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * 日志记录过滤器
 * 
 * 记录每个请求的 traceId、响应时间、状态码
 */
@Component
@Slf4j
public class LoggingFilter implements GlobalFilter, Ordered {

    private static final String TRACE_ID_HEADER = "X-Trace-Id";
    private static final String START_TIME_ATTR = "startTime";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        
        // 生成或获取 traceId
        String traceId = request.getHeaders().getFirst(TRACE_ID_HEADER);
        if (traceId == null || traceId.isEmpty()) {
            traceId = generateTraceId();
        }

        // 记录开始时间
        final long startTime = System.currentTimeMillis();
        final String finalTraceId = traceId;
        
        exchange.getAttributes().put(START_TIME_ATTR, startTime);

        // 添加 traceId 到请求头
        ServerHttpRequest mutatedRequest = request.mutate()
                .header(TRACE_ID_HEADER, traceId)
                .build();

        // 记录请求日志
        logRequest(mutatedRequest, traceId);

        ServerWebExchange mutatedExchange = exchange.mutate().request(mutatedRequest).build();
        mutatedExchange.getResponse().beforeCommit(() -> {
            mutatedExchange.getResponse().getHeaders().set(TRACE_ID_HEADER, finalTraceId);
            return Mono.empty();
        });

        return chain.filter(mutatedExchange)
                .doFinally(signalType -> logResponse(mutatedExchange, finalTraceId, startTime));
    }

    /**
     * 生成 traceId
     */
    private String generateTraceId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /**
     * 记录请求日志
     */
    private void logRequest(ServerHttpRequest request, String traceId) {
        log.info("traceId={} phase=request method={} path={} remote={}",
                traceId,
                request.getMethod(),
                request.getPath().value(),
                request.getRemoteAddress());
    }

    /**
     * 记录响应日志
     */
    private void logResponse(ServerWebExchange exchange, String traceId, long startTime) {
        long duration = System.currentTimeMillis() - startTime;
        int statusCode = exchange.getResponse().getStatusCode() != null
                ? exchange.getResponse().getStatusCode().value()
                : 0;

        log.info("traceId={} phase=response status={} durationMs={} path={}",
                traceId,
                statusCode,
                duration,
                exchange.getRequest().getPath().value());
    }

    @Override
    public int getOrder() {
        return -200; // 最高优先级
    }
}
