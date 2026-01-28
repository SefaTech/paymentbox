package com.example.paymentbox.fraud.dto;

import java.math.BigDecimal;

public record FraudCheckRequestDto(
        String userId,
        String eventType, // TRANSFER, TOPUP, DEBIT
        BigDecimal amount,
        String targetUserId, // Transfer için hedef kullanıcı
        String ipAddress,
        String userAgent
) {
}
