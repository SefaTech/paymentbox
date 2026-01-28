package com.example.paymentbox.wallet.dto;

import com.example.paymentbox.wallet.domain.Wallet;

import java.math.BigDecimal;

public record WalletDto(
        Long id,
        String userId,
        BigDecimal balance
) {

    public static WalletDto from(Wallet wallet) {
        return new WalletDto(wallet.getId(), wallet.getUserId(), wallet.getBalance());
    }
}

