package com.example.paymentbox.transfer.service;

import com.example.paymentbox.fraud.dto.FraudCheckRequestDto;
import com.example.paymentbox.fraud.dto.FraudCheckResponseDto;
import com.example.paymentbox.fraud.service.FraudDetectionService;
import com.example.paymentbox.transfer.domain.MoneyTransfer;
import com.example.paymentbox.transfer.domain.TransferStatus;
import com.example.paymentbox.transfer.dto.MoneyTransferRequestDto;
import com.example.paymentbox.transfer.dto.MoneyTransferResponseDto;
import com.example.paymentbox.transfer.repository.MoneyTransferRepository;
import com.example.paymentbox.wallet.domain.Wallet;
import com.example.paymentbox.wallet.repository.WalletRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MoneyTransferService {

    private final MoneyTransferRepository transferRepository;
    private final WalletRepository walletRepository;
    private final FraudDetectionService fraudDetectionService;

    @Transactional
    public MoneyTransferResponseDto transfer(MoneyTransferRequestDto request) {
        if (request.fromUserId().equals(request.toUserId())) {
            throw new IllegalArgumentException("fromUserId and toUserId must be different");
        }

        // Fraud detection check
        String ipAddress = getClientIpAddress();
        String userAgent = getUserAgent();
        FraudCheckRequestDto fraudRequest = new FraudCheckRequestDto(
                request.fromUserId(),
                "TRANSFER",
                request.amount(),
                request.toUserId(),
                ipAddress,
                userAgent
        );
        FraudCheckResponseDto fraudCheck = fraudDetectionService.checkFraud(fraudRequest);
        if (fraudCheck.blocked()) {
            MoneyTransfer failed = createTransferEntity(request, TransferStatus.FAILED);
            transferRepository.save(failed);
            throw new IllegalStateException("Transaction blocked by fraud detection: " + fraudCheck.reason());
        }

        BigDecimal amount = request.amount();

        Wallet fromWallet = walletRepository.findByUserIdForUpdate(request.fromUserId())
                .orElseThrow(() -> new IllegalStateException("Source wallet not found for user " + request.fromUserId()));

        if (fromWallet.getBalance().compareTo(amount) < 0) {
            MoneyTransfer failed = createTransferEntity(request, TransferStatus.FAILED);
            transferRepository.save(failed);
            throw new IllegalArgumentException("Insufficient balance for transfer");
        }

        Wallet toWallet = walletRepository.findByUserIdForUpdate(request.toUserId())
                .orElseGet(() -> walletRepository.save(new Wallet(null, request.toUserId(), BigDecimal.ZERO)));

        fromWallet.setBalance(fromWallet.getBalance().subtract(amount));
        toWallet.setBalance(toWallet.getBalance().add(amount));

        walletRepository.save(fromWallet);
        walletRepository.save(toWallet);

        MoneyTransfer transfer = createTransferEntity(request, TransferStatus.COMPLETED);
        MoneyTransfer saved = transferRepository.save(transfer);

        return MoneyTransferResponseDto.from(saved);
    }

    @Transactional(readOnly = true)
    public List<MoneyTransferResponseDto> listTransfersForUser(String userId) {
        return transferRepository.findByFromUserIdOrToUserIdOrderByCreatedAtDesc(userId, userId)
                .stream()
                .map(MoneyTransferResponseDto::from)
                .toList();
    }

    private MoneyTransfer createTransferEntity(MoneyTransferRequestDto request, TransferStatus status) {
        MoneyTransfer transfer = new MoneyTransfer();
        transfer.setFromUserId(request.fromUserId());
        transfer.setToUserId(request.toUserId());
        transfer.setAmount(request.amount());
        transfer.setStatus(status);
        transfer.setDescription(request.description());
        transfer.setCreatedAt(OffsetDateTime.now());
        return transfer;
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

