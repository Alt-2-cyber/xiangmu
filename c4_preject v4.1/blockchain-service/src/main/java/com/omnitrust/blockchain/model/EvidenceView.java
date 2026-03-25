package com.omnitrust.blockchain.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EvidenceView {
    private String id;
    private String eventId;
    private String hash;
    private String txId;
    private Long blockNumber;
    private boolean verified;
    private String timestamp;
    private String type;
}
