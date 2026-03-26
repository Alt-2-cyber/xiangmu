package com.omnitrust.collector.performance;

import com.omnitrust.collector.config.CollectorProperties;
import com.omnitrust.collector.grpc.*;
import com.omnitrust.collector.model.SecurityEvent;
import com.omnitrust.collector.service.DataNormalizer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 性能测试
 * 
 * 验证是否达到 10,000 QPS 的性能要求
 *
 * @author OmniTrust Team
 * @version 1.0.0
 */
@Tag("performance")
class PerformanceTest {

    private DataNormalizer dataNormalizer;
    private CollectorProperties properties;

    @BeforeEach
    void setUp() {
        properties = new CollectorProperties();
        properties.getSensitive().setEnabled(true);
        properties.getSensitive().setSensitiveHeaders(java.util.List.of("authorization", "cookie"));
        properties.getSensitive().setSensitiveParams(java.util.List.of("password", "token"));
        properties.getSensitive().setMaskChar("******");
        properties.getSensitive().setMaxBodyLength(4096);
        
        dataNormalizer = new DataNormalizer(properties);
    }

    @Test
    @DisplayName("测试数据标准化性能 - 应达到 10,000 QPS")
    void testNormalizationPerformance() {
        int targetQPS = 10000;
        int testCount = 10000;
        long startTime = System.currentTimeMillis();
        
        // 创建测试请求流
        Flux<CollectRequest> requestFlux = Flux.range(0, testCount)
                .map(this::createTestRequest);
        
        // 执行标准化
        Flux<SecurityEvent> eventFlux = requestFlux
                .map(dataNormalizer::normalize);
        
        // 验证处理完成
        StepVerifier.create(eventFlux)
                .expectNextCount(testCount)
                .verifyComplete();
        
        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;
        double actualQPS = (testCount * 1000.0) / duration;
        
        System.out.println("========================================");
        System.out.println("数据标准化性能测试结果:");
        System.out.println("处理数量: " + testCount);
        System.out.println("处理时间: " + duration + " ms");
        System.out.println("实际QPS: " + String.format("%.2f", actualQPS));
        System.out.println("目标QPS: " + targetQPS);
        System.out.println("========================================");
        
        // 验证是否达到目标QPS
        assertTrue(actualQPS >= targetQPS, 
                String.format("QPS %.2f 低于目标 %d", actualQPS, targetQPS));
    }

    @Test
    @DisplayName("测试并发处理能力")
    void testConcurrentProcessing() throws InterruptedException {
        int concurrency = 100;
        int requestsPerThread = 100;
        int totalRequests = concurrency * requestsPerThread;
        
        CountDownLatch latch = new CountDownLatch(concurrency);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);
        
        long startTime = System.currentTimeMillis();
        
        // 创建并发任务
        for (int i = 0; i < concurrency; i++) {
            new Thread(() -> {
                try {
                    for (int j = 0; j < requestsPerThread; j++) {
                        try {
                            CollectRequest request = createTestRequest(j);
                            SecurityEvent event = dataNormalizer.normalize(request);
                            
                            // 验证事件创建成功
                            if (event != null && event.getEventId() != null) {
                                successCount.incrementAndGet();
                            } else {
                                failureCount.incrementAndGet();
                            }
                        } catch (Exception e) {
                            failureCount.incrementAndGet();
                        }
                    }
                } finally {
                    latch.countDown();
                }
            }).start();
        }
        
        // 等待所有任务完成
        assertTrue(latch.await(30, TimeUnit.SECONDS));
        
        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;
        double actualQPS = (totalRequests * 1000.0) / duration;
        
        System.out.println("========================================");
        System.out.println("并发处理性能测试结果:");
        System.out.println("并发数: " + concurrency);
        System.out.println("总请求数: " + totalRequests);
        System.out.println("处理时间: " + duration + " ms");
        System.out.println("实际QPS: " + String.format("%.2f", actualQPS));
        System.out.println("成功数: " + successCount.get());
        System.out.println("失败数: " + failureCount.get());
        System.out.println("========================================");
        
        // 验证所有请求都成功处理
        assertEquals(totalRequests, successCount.get());
        assertEquals(0, failureCount.get());
    }

    @Test
    @DisplayName("测试批量处理性能")
    void testBatchProcessingPerformance() {
        int batchSize = 100;
        int batchCount = 100;
        int totalEvents = batchSize * batchCount;
        
        long startTime = System.currentTimeMillis();
        
        // 创建批量事件流并测试标准化性能
        Flux<SecurityEvent> eventFlux = Flux.range(0, totalEvents)
                .map(i -> {
                    CollectRequest request = createTestRequest(i);
                    return dataNormalizer.normalize(request);
                });
        
        // 验证处理完成
        StepVerifier.create(eventFlux)
                .expectNextCount(totalEvents)
                .verifyComplete();
        
        long endTime = System.currentTimeMillis();
        long duration = endTime - startTime;
        double actualQPS = (totalEvents * 1000.0) / duration;
        
        System.out.println("========================================");
        System.out.println("批量处理性能测试结果:");
        System.out.println("批量大小: " + batchSize);
        System.out.println("批量数量: " + batchCount);
        System.out.println("总事件数: " + totalEvents);
        System.out.println("处理时间: " + duration + " ms");
        System.out.println("实际QPS: " + String.format("%.2f", actualQPS));
        System.out.println("========================================");
    }

    @Test
    @DisplayName("测试处理延迟 - P99 应小于 50ms")
    void testProcessingLatency() {
        int testCount = 1000;
        long[] latencies = new long[testCount];
        
        for (int i = 0; i < testCount; i++) {
            long start = System.nanoTime();
            
            CollectRequest request = createTestRequest(i);
            SecurityEvent event = dataNormalizer.normalize(request);
            
            long end = System.nanoTime();
            latencies[i] = (end - start) / 1_000_000; // 转换为毫秒
        }
        
        // 排序计算P99
        java.util.Arrays.sort(latencies);
        int p99Index = (int) (testCount * 0.99);
        long p99Latency = latencies[p99Index];
        
        System.out.println("========================================");
        System.out.println("处理延迟测试结果:");
        System.out.println("测试数量: " + testCount);
        System.out.println("P50延迟: " + latencies[(int)(testCount * 0.50)] + " ms");
        System.out.println("P95延迟: " + latencies[(int)(testCount * 0.95)] + " ms");
        System.out.println("P99延迟: " + p99Latency + " ms");
        System.out.println("最大延迟: " + latencies[testCount - 1] + " ms");
        System.out.println("========================================");
        
        // 验证P99延迟小于50ms
        assertTrue(p99Latency < 50, 
                String.format("P99延迟 %d ms 超过目标 50 ms", p99Latency));
    }

    /**
     * 创建测试请求
     */
    private CollectRequest createTestRequest(int index) {
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        headers.put("User-Agent", "TestClient/1.0");

        RequestMetadata metadata = RequestMetadata.newBuilder()
                .setMethod("GET")
                .setUri("/api/test/" + index)
                .setProtocol("HTTP/1.1")
                .putAllHeaders(headers)
                .setSourceIp("192.168.1." + (index % 256))
                .setSourcePort(54321 + index)
                .setDestinationIp("10.0.0.1")
                .setDestinationPort(8080)
                .build();

        return CollectRequest.newBuilder()
                .setMetadata(metadata)
                .setSourceType(SourceType.SOURCE_TYPE_SIDECAR)
                .setSourceId("sidecar-" + index)
                .setTimestamp(System.currentTimeMillis())
                .build();
    }
}
