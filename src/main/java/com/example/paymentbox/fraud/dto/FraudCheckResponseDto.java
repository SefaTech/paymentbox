package com.example.paymentbox.fraud.dto;

import com.example.paymentbox.fraud.domain.RiskLevel;

import java.util.List;

public record FraudCheckResponseDto(
        Integer riskScore, // 0-100
        RiskLevel riskLevel,
        Boolean blocked,
        List<String> triggeredRules,
        String reason
) {
}
