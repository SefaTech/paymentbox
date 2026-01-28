package com.example.paymentbox.fraud.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "fraud_events")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FraudEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String userId;

    @Column(nullable = false, length = 50)
    private String eventType; // TRANSFER, TOPUP, DEBIT

    @Column(precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RiskLevel riskLevel;

    @Column(nullable = false)
    private Integer riskScore; // 0-100

    @Column(length = 500)
    private String triggeredRules; // JSON veya comma-separated

    @Column(nullable = false)
    private Boolean blocked;

    @Column(length = 1000)
    private String details; // Additional fraud details

    @Column(nullable = false)
    private OffsetDateTime createdAt;

    @Column(length = 50)
    private String ipAddress;

    @Column(length = 500)
    private String userAgent;
}
