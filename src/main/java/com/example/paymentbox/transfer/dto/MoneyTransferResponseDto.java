package com.example.paymentbox.transfer.dto;

import com.example.paymentbox.transfer.domain.MoneyTransfer;
import com.example.paymentbox.transfer.domain.TransferStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record MoneyTransferResponseDto(
        Long id,
        String fromUserId,
        String toUserId,
        BigDecimal amount,
        TransferStatus status,
        String description,
        OffsetDateTime createdAt
) {

    public static MoneyTransferResponseDto from(MoneyTransfer transfer) {
        return new MoneyTransferResponseDto(
                transfer.getId(),
                transfer.getFromUserId(),
                transfer.getToUserId(),
                transfer.getAmount(),
                transfer.getStatus(),
                transfer.getDescription(),
                transfer.getCreatedAt()
        );
    }
}

