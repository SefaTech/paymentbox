package com.example.paymentbox.wallet.service;

import com.example.paymentbox.fraud.dto.FraudCheckRequestDto;
import com.example.paymentbox.fraud.dto.FraudCheckResponseDto;
import com.example.paymentbox.fraud.service.FraudDetectionService;
import com.example.paymentbox.wallet.controller.WalletController;
import com.example.paymentbox.wallet.domain.Wallet;
import com.example.paymentbox.wallet.dto.WalletDto;
import com.example.paymentbox.wallet.repository.WalletRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletRepository walletRepository;
    private final FraudDetectionService fraudDetectionService;

    @Transactional(readOnly = true)
    public WalletDto getWallet(String userId) {
        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseGet(() -> walletRepository.save(new Wallet(null, userId, BigDecimal.ZERO)));
        return WalletDto.from(wallet);
    }

    @Transactional
    public WalletDto topUp(String userId, WalletController.TopUpRequest request) {
        // Fraud detection check
        String ipAddress = getClientIpAddress();
        String userAgent = getUserAgent();
        FraudCheckRequestDto fraudRequest = new FraudCheckRequestDto(
                userId,
                "TOPUP",
                request.amount(),
                null,
                ipAddress,
                userAgent
        );
        FraudCheckResponseDto fraudCheck = fraudDetectionService.checkFraud(fraudRequest);
        if (fraudCheck.blocked()) {
            throw new IllegalStateException("Topup blocked by fraud detection: " + fraudCheck.reason());
        }

        Wallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseGet(() -> walletRepository.save(new Wallet(null, userId, BigDecimal.ZERO)));
        wallet.setBalance(wallet.getBalance().add(request.amount()));
        return WalletDto.from(walletRepository.save(wallet));
    }

    @Transactional
    public WalletDto debit(String userId, WalletController.DebitRequest request) {
        // Fraud detection check
        String ipAddress = getClientIpAddress();
        String userAgent = getUserAgent();
        FraudCheckRequestDto fraudRequest = new FraudCheckRequestDto(
                userId,
                "DEBIT",
                request.amount(),
                null,
                ipAddress,
                userAgent
        );
        FraudCheckResponseDto fraudCheck = fraudDetectionService.checkFraud(fraudRequest);
        if (fraudCheck.blocked()) {
            throw new IllegalStateException("Debit blocked by fraud detection: " + fraudCheck.reason());
        }

        Wallet wallet = walletRepository.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new IllegalStateException("Wallet not found for user " + userId));

        if (wallet.getBalance().compareTo(request.amount()) < 0) {
            throw new IllegalArgumentException("Insufficient wallet balance");
        }

        wallet.setBalance(wallet.getBalance().subtract(request.amount()));
        return WalletDto.from(walletRepository.save(wallet));
    }

    private String getClientIpAddress() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                String xForwardedFor = request.getHeader("X-Forwarded-For");
                if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
                    return xForwardedFor.split(",")[0].trim();
                }
                return request.getRemoteAddr();
            }
        } catch (Exception e) {
            // Ignore
        }
        return "unknown";
    }

    private String getUserAgent() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                return attributes.getRequest().getHeader("User-Agent");
            }
        } catch (Exception e) {
            // Ignore
        }
        return "unknown";
    }
}

