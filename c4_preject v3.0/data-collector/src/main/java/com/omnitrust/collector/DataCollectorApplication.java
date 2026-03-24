package com.omnitrust.collector;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * 数据采集服务主应用
 * 
 * 负责接收来自eBPF探针、Sidecar代理的多模态数据，
 * 进行标准化处理后写入Kafka
 *
 * @author OmniTrust Team
 * @version 1.0.0
 */
@SpringBootApplication
@EnableAsync
public class DataCollectorApplication {

    public static void main(String[] args) {
        SpringApplication.run(DataCollectorApplication.class, args);
    }
}
