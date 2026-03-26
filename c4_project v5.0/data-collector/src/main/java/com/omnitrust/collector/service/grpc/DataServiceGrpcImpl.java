package com.omnitrust.collector.service.grpc;

import com.omnitrust.collector.grpc.*;
import com.omnitrust.collector.model.SecurityEvent;
import com.omnitrust.collector.service.DataNormalizer;
import com.omnitrust.collector.service.KafkaProducerService;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.devh.boot.grpc.server.service.GrpcService;
import reactor.core.publisher.Mono;

import java.time.Instant;

/**
 * gRPC数据采集服务实现
 *
 * @author OmniTrust Team
 * @version 1.0.0
 */
@Slf4j
@GrpcService
@RequiredArgsConstructor
public class DataServiceGrpcImpl extends DataServiceGrpc.DataServiceImplBase {

    private final DataNormalizer dataNormalizer;
    private final KafkaProducerService kafkaProducerService;

    /**
     * 单条数据采集
     */
    @Override
    public void collect(CollectRequest request, StreamObserver<CollectResponse> responseObserver) {
        log.debug("Received collect request: sourceType={}, sourceId={}",
                request.getSourceType(), request.getSourceId());

        try {
            // 标准化数据
            SecurityEvent event = dataNormalizer.normalize(request);

            // 发送到Kafka
            kafkaProducerService.sendEvent(event)
                    .subscribe(
                            success -> {
                                CollectResponse response = CollectResponse.newBuilder()
                                        .setEventId(event.getEventId())
                                        .setStatus(success ? ProcessStatus.PROCESS_STATUS_SUCCESS 
                                                : ProcessStatus.PROCESS_STATUS_FAILED)
                                        .setProcessedTimestamp(System.currentTimeMillis())
                                        .build();
                                responseObserver.onNext(response);
                                responseObserver.onCompleted();
                            },
                            error -> {
                                log.error("Failed to process collect request: {}", error.getMessage());
                                CollectResponse response = CollectResponse.newBuilder()
                                        .setEventId(event.getEventId())
                                        .setStatus(ProcessStatus.PROCESS_STATUS_FAILED)
                                        .setErrorMessage(error.getMessage())
                                        .setProcessedTimestamp(System.currentTimeMillis())
                                        .build();
                                responseObserver.onNext(response);
                                responseObserver.onCompleted();
                            }
                    );
        } catch (Exception e) {
            log.error("Error processing collect request: {}", e.getMessage(), e);
            CollectResponse response = CollectResponse.newBuilder()
                    .setStatus(ProcessStatus.PROCESS_STATUS_FAILED)
                    .setErrorMessage(e.getMessage())
                    .setProcessedTimestamp(System.currentTimeMillis())
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        }
    }

    /**
     * 批量数据采集（流式）
     */
    @Override
    public StreamObserver<CollectRequest> collectStream(StreamObserver<CollectResponse> responseObserver) {
        return new StreamObserver<>() {
            private int successCount = 0;
            private int failureCount = 0;
            private String lastEventId = "";

            @Override
            public void onNext(CollectRequest request) {
                try {
                    SecurityEvent event = dataNormalizer.normalize(request);
                    lastEventId = event.getEventId();

                    kafkaProducerService.sendEvent(event)
                            .subscribe(
                                    success -> {
                                        if (success) {
                                            successCount++;
                                        } else {
                                            failureCount++;
                                        }
                                    },
                                    error -> {
                                        log.error("Failed to send event in stream: {}", error.getMessage());
                                        failureCount++;
                                    }
                            );
                } catch (Exception e) {
                    log.error("Error processing request in stream: {}", e.getMessage());
                    failureCount++;
                }
            }

            @Override
            public void onError(Throwable t) {
                log.error("Error in collect stream: {}", t.getMessage());
                responseObserver.onError(t);
            }

            @Override
            public void onCompleted() {
                CollectResponse response = CollectResponse.newBuilder()
                        .setEventId(lastEventId)
                        .setStatus(failureCount == 0 ? ProcessStatus.PROCESS_STATUS_SUCCESS 
                                : ProcessStatus.PROCESS_STATUS_FAILED)
                        .setProcessedTimestamp(System.currentTimeMillis())
                        .build();
                responseObserver.onNext(response);
                responseObserver.onCompleted();

                log.debug("Stream completed: success={}, failure={}", successCount, failureCount);
            }
        };
    }

    /**
     * 双向流式数据采集
     */
    @Override
    public StreamObserver<CollectRequest> collectBidirectionalStream(
            StreamObserver<CollectResponse> responseObserver) {
        return new StreamObserver<>() {
            @Override
            public void onNext(CollectRequest request) {
                try {
                    SecurityEvent event = dataNormalizer.normalize(request);

                    kafkaProducerService.sendEvent(event)
                            .subscribe(
                                    success -> {
                                        CollectResponse response = CollectResponse.newBuilder()
                                                .setEventId(event.getEventId())
                                                .setStatus(success ? ProcessStatus.PROCESS_STATUS_SUCCESS 
                                                        : ProcessStatus.PROCESS_STATUS_FAILED)
                                                .setProcessedTimestamp(System.currentTimeMillis())
                                                .build();
                                        responseObserver.onNext(response);
                                    },
                                    error -> {
                                        log.error("Failed in bidirectional stream: {}", error.getMessage());
                                        CollectResponse response = CollectResponse.newBuilder()
                                                .setEventId(event.getEventId())
                                                .setStatus(ProcessStatus.PROCESS_STATUS_FAILED)
                                                .setErrorMessage(error.getMessage())
                                                .setProcessedTimestamp(System.currentTimeMillis())
                                                .build();
                                        responseObserver.onNext(response);
                                    }
                            );
                } catch (Exception e) {
                    log.error("Error in bidirectional stream: {}", e.getMessage());
                }
            }

            @Override
            public void onError(Throwable t) {
                log.error("Error in bidirectional stream: {}", t.getMessage());
                responseObserver.onError(t);
            }

            @Override
            public void onCompleted() {
                responseObserver.onCompleted();
            }
        };
    }
}
