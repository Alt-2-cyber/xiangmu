package com.omnitrust.alert;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Alert Service
 * 
 * 告警服务，接收高风险事件，聚合告警，并通过 WebSocket 推送
 *
 * @author OmniTrust Team
 * @version 1.0.0
 */
@SpringBootApplication
@EnableScheduling
public class AlertServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(AlertServiceApplication.class, args);
    }
}
