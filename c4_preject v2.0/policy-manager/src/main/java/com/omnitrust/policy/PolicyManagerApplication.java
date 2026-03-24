package com.omnitrust.policy;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Policy Manager Service
 * 
 * 策略管理服务，负责维护安全策略并与 OPA 集成进行决策
 *
 * @author OmniTrust Team
 * @version 1.0.0
 */
@SpringBootApplication
@EnableCaching
@EnableAsync
public class PolicyManagerApplication {

    public static void main(String[] args) {
        SpringApplication.run(PolicyManagerApplication.class, args);
    }
}
