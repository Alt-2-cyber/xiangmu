package com.omnitrust.collector.config;

import io.grpc.Server;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;
import javax.annotation.PreDestroy;
import java.io.IOException;

/**
 * gRPC服务器配置
 *
 * @author OmniTrust Team
 * @version 1.0.0
 */
@Slf4j
@Configuration
public class GrpcConfig {

    @Value("${grpc.server.port:9090}")
    private int grpcPort;

    @PostConstruct
    public void init() {
        log.info("gRPC Server configured on port: {}", grpcPort);
    }
}
