package com.omnitrust.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * 限流过滤器
 * 
 * 基于令牌桶算法的限流
 */
@Component
@Slf4j
public class RateLimitFilter implements GlobalFilter, Ordered {

    private final ReactiveStringRedisTemplate redisTemplate;

    @Value("${rate-limit.enabled:true}")
    private boolean rateLimitEnabled;

    @Value("${rate-limit.requests-per-second:100}")
    private int requestsPerSecond;

    @Value("${rate-limit.burst-capacity:200}")
    private int burstCapacity;

    public RateLimitFilter(ReactiveStringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!rateLimitEnabled) {
            return chain.filter(exchange);
        }

        ServerHttpRequest request = exchange.getRequest();
        String key = buildKey(request);

        return isAllowed(key)
                .flatMap(allowed -> {
                    if (allowed) {
                        return chain.filter(exchange);
                    } else {
                        log.warn("Rate limit exceeded for key: {}", key);
                        return onError(exchange);
                    }
                });
    }

    /**
     * 构建限流键
     */
    private String buildKey(ServerHttpRequest request) {
        // 基于 IP 限流
        String ip = request.getRemoteAddress() != null 
                ? request.getRemoteAddress().getAddress().getHostAddress() 
                : "unknown";
        
        // 也可以基于用户限流
        String userId = request.getHeaders().getFirst("X-User-Id");
        
        if (userId != null) {
            return "rate_limit:user:" + userId;
        }
        return "rate_limit:ip:" + ip;
    }

    /**
     * 检查是否允许
     * 
     * 使用简单的计数器算法（生产环境建议使用令牌桶或漏桶）
     */
    private Mono<Boolean> isAllowed(String key) {
        String counterKey = key + ":counter";
        String timestampKey = key + ":timestamp";

        return redisTemplate.opsForValue().get(timestampKey)
                .flatMap(timestamp -> {
                    long currentSecond = System.currentTimeMillis() / 1000;
                    long lastSecond = Long.parseLong(timestamp);
                    
                    if (currentSecond - lastSecond >= 1) {
                        // 新的一秒，重置计数器
                        return redisTemplate.opsForValue().set(timestampKey, String.valueOf(currentSecond))
                                .then(redisTemplate.opsForValue().set(counterKey, "1"))
                                .thenReturn(true);
                    } else {
                        // 同一秒内，检查计数
                        return redisTemplate.opsForValue().increment(counterKey)
                                .map(count -> count <= requestsPerSecond);
                    }
                })
                .switchIfEmpty(
                        // 第一次请求
                        redisTemplate.opsForValue().set(timestampKey, 
                                String.valueOf(System.currentTimeMillis() / 1000))
                                .then(redisTemplate.opsForValue().set(counterKey, "1"))
                                .thenReturn(true)
                );
    }

    /**
     * 返回错误
     */
    private Mono<Void> onError(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        exchange.getResponse().getHeaders().add("Content-Type", "application/json");
        
        String errorBody = "{\"error\":\"Rate limit exceeded\",\"status\":429}";
        
        return exchange.getResponse()
                .writeWith(Mono.just(exchange.getResponse()
                        .bufferFactory()
                        .wrap(errorBody.getBytes())));
    }

    @Override
    public int getOrder() {
        return -50; // JWT 之后
    }
}
