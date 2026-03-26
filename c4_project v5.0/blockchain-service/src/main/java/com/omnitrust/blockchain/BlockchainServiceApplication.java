package com.omnitrust.blockchain;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Blockchain Service
 * 
 * 区块链服务，与 Hyperledger Fabric 联盟链交互
 *
 * @author OmniTrust Team
 * @version 1.0.0
 */
@SpringBootApplication
@EnableAsync
public class BlockchainServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(BlockchainServiceApplication.class, args);
    }
}
