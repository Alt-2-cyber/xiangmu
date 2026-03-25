package com.omnitrust.attack;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Attack Automation Service
 * 
 * 自动化攻防服务，负责调度红队 AI 生成攻击样本，在沙箱中执行
 *
 * @author OmniTrust Team
 * @version 1.0.0
 */
@SpringBootApplication
@EnableScheduling
public class AttackAutomationApplication {

    public static void main(String[] args) {
        SpringApplication.run(AttackAutomationApplication.class, args);
    }
}
