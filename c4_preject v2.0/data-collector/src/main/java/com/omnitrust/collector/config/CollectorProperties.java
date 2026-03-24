package com.omnitrust.collector.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * 数据采集器配置属性
 *
 * @author OmniTrust Team
 * @version 1.0.0
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "collector")
public class CollectorProperties {

    /**
     * Kafka 配置
     */
    private KafkaConfig kafka = new KafkaConfig();

    /**
     * 脱敏配置
     */
    private SensitiveConfig sensitive = new SensitiveConfig();

    /**
     * 性能配置
     */
    private PerformanceConfig performance = new PerformanceConfig();

    @Data
    public static class KafkaConfig {
        /**
         * 原始事件主题
         */
        private String rawEventsTopic = "raw-events";

        /**
         * 批量发送大小
         */
        private int batchSize = 100;

        /**
         * 批量发送间隔（毫秒）
         */
        private long batchIntervalMs = 100;

        /**
         * 发送超时（毫秒）
         */
        private long sendTimeoutMs = 5000;
    }

    @Data
    public static class SensitiveConfig {
        /**
         * 是否启用脱敏
         */
        private boolean enabled = true;

        /**
         * 敏感请求头列表
         */
        private List<String> sensitiveHeaders = List.of(
            "authorization",
            "cookie",
            "x-api-key",
            "x-auth-token",
            "proxy-authorization"
        );

        /**
         * 敏感参数列表
         */
        private List<String> sensitiveParams = List.of(
            "password",
            "passwd",
            "pwd",
            "secret",
            "token",
            "api_key",
            "apikey",
            "access_token",
            "refresh_token"
        );

        /**
         * 脱敏替换字符
         */
        private String maskChar = "******";

        /**
         * 请求体最大保留长度
         */
        private int maxBodyLength = 4096;
    }

    @Data
    public static class PerformanceConfig {
        /**
         * 最大并发处理数
         */
        private int maxConcurrency = 10000;

        /**
         * 队列容量
         */
        private int queueCapacity = 50000;

        /**
         * 处理超时（毫秒）
         */
        private long processingTimeoutMs = 1000;
    }
}
