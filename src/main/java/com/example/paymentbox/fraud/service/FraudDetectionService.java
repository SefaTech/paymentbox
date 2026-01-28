package com.example.paymentbox.fraud.service;

import com.example.paymentbox.fraud.domain.FraudEvent;
import com.example.paymentbox.fraud.domain.RiskLevel;
import com.example.paymentbox.fraud.dto.FraudCheckRequestDto;
import com.example.paymentbox.fraud.dto.FraudCheckResponseDto;
import com.example.paymentbox.fraud.repository.FraudEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class FraudDetectionService {

    private final FraudEventRepository fraudEventRepository;

    @Value("${fraud.velocity.window-minutes:5}")
    private int velocityWindowMinutes;

    @Value("${fraud.velocity.max-transactions:10}")
    private int maxTransactionsPerWindow;

    @Value("${fraud.amount.max-transfer:100000}")
    private BigDecimal maxTransferAmount;

    @Value("${fraud.amount.max-topup:50000}")
    private BigDecimal maxTopupAmount;

    @Value("${fraud.pattern.max-same-target:5}")
    private int maxTransfersToSameTarget;

    @Value("${fraud.risk-score.threshold-high:70}")
    private int highRiskThreshold;

    @Value("${fraud.risk-score.threshold-critical:90}")
    private int criticalRiskThreshold;

    @Transactional
    public FraudCheckResponseDto checkFraud(FraudCheckRequestDto request) {
        List<String> triggeredRules = new ArrayList<>();
        int riskScore = 0;

        OffsetDateTime since = OffsetDateTime.now().minusMinutes(velocityWindowMinutes);

        // Rule 1: Velocity Check - Kısa sürede çok fazla işlem
        long transactionCount = fraudEventRepository.countEventsByUserAndTypeSince(
                request.userId(), request.eventType(), since);
        if (transactionCount >= maxTransactionsPerWindow) {
            riskScore += 30;
            triggeredRules.add("VELOCITY_CHECK: " + transactionCount + " transactions in last " +
                    velocityWindowMinutes + " minutes");
        }

        // Rule 2: Amount Threshold - Çok yüksek tutar
        if ("TRANSFER".equals(request.eventType()) && request.amount().compareTo(maxTransferAmount) > 0) {
            riskScore += 25;
            triggeredRules.add("AMOUNT_THRESHOLD: Transfer amount " + request.amount() +
                    " exceeds limit " + maxTransferAmount);
        }
        if ("TOPUP".equals(request.eventType()) && request.amount().compareTo(maxTopupAmount) > 0) {
            riskScore += 20;
            triggeredRules.add("AMOUNT_THRESHOLD: Topup amount " + request.amount() +
                    " exceeds limit " + maxTopupAmount);
        }

        // Rule 3: Suspicious Pattern - Aynı hedefe sık transfer
        if ("TRANSFER".equals(request.eventType()) && request.targetUserId() != null) {
            String pattern = "%\"targetUserId\":\"" + request.targetUserId() + "\"%";
            long transfersToTarget = fraudEventRepository.countTransfersToTargetSince(pattern, since);
            if (transfersToTarget >= maxTransfersToSameTarget) {
                riskScore += 20;
                triggeredRules.add("SUSPICIOUS_PATTERN: " + transfersToTarget +
                        " transfers to same target in last " + velocityWindowMinutes + " minutes");
            }
        }

        // Rule 4: High Risk History - Geçmişte yüksek riskli işlemler
        List<FraudEvent> highRiskHistory = fraudEventRepository.findHighRiskEventsByUserSince(
                request.userId(), since);
        if (!highRiskHistory.isEmpty()) {
            riskScore += 15;
            triggeredRules.add("HIGH_RISK_HISTORY: " + highRiskHistory.size() +
                    " high risk events in recent history");
        }

        // Rule 5: Large Amount in Short Time - Kısa sürede büyük tutar
        BigDecimal totalAmount = fraudEventRepository.sumAmountByUserAndTypeSince(
                request.userId(), request.eventType(), since);
        if (totalAmount.compareTo(maxTransferAmount.multiply(BigDecimal.valueOf(2))) > 0) {
            riskScore += 25;
            triggeredRules.add("LARGE_AMOUNT_VELOCITY: Total " + totalAmount +
                    " in last " + velocityWindowMinutes + " minutes");
        }

        // Risk seviyesini belirle
        RiskLevel riskLevel = determineRiskLevel(riskScore);
        boolean blocked = riskLevel == RiskLevel.CRITICAL || riskLevel == RiskLevel.HIGH;

        // Fraud event kaydı oluştur
        FraudEvent fraudEvent = new FraudEvent();
        fraudEvent.setUserId(request.userId());
        fraudEvent.setEventType(request.eventType());
        fraudEvent.setAmount(request.amount());
        fraudEvent.setRiskLevel(riskLevel);
        fraudEvent.setRiskScore(riskScore);
        fraudEvent.setTriggeredRules(String.join("; ", triggeredRules));
        fraudEvent.setBlocked(blocked);
        fraudEvent.setDetails(buildDetails(request));
        fraudEvent.setCreatedAt(OffsetDateTime.now());
        fraudEvent.setIpAddress(request.ipAddress());
        fraudEvent.setUserAgent(request.userAgent());
        fraudEventRepository.save(fraudEvent);

        if (blocked) {
            log.warn("Fraud detected and blocked. userId={}, riskScore={}, riskLevel={}, rules={}",
                    request.userId(), riskScore, riskLevel, triggeredRules);
        }

        return new FraudCheckResponseDto(
                riskScore,
                riskLevel,
                blocked,
                triggeredRules,
                blocked ? "Transaction blocked due to fraud risk" : null
        );
    }

    private RiskLevel determineRiskLevel(int riskScore) {
        if (riskScore >= criticalRiskThreshold) {
            return RiskLevel.CRITICAL;
        } else if (riskScore >= highRiskThreshold) {
            return RiskLevel.HIGH;
        } else if (riskScore >= 40) {
            return RiskLevel.MEDIUM;
        } else {
            return RiskLevel.LOW;
        }
    }

    private String buildDetails(FraudCheckRequestDto request) {
        return String.format("{\"targetUserId\":\"%s\",\"ipAddress\":\"%s\"}",
                request.targetUserId() != null ? request.targetUserId() : "",
                request.ipAddress() != null ? request.ipAddress() : "");
    }
}
