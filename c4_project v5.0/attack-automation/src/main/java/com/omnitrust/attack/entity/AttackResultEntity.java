package com.omnitrust.attack.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "attack_results")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttackResultEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private String id;

    @Column(name = "report_id", nullable = false)
    private String reportId;

    @Column(name = "type", nullable = false)
    private String type;

    @Column(name = "target")
    private String target;

    @Column(name = "payload", columnDefinition = "TEXT")
    private String payload;

    @Column(name = "success")
    private Boolean success;

    @Column(name = "blocked")
    private Boolean blocked;

    @Column(name = "response_time")
    private Integer responseTime;

    @Column(name = "timestamp")
    private LocalDateTime timestamp;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
