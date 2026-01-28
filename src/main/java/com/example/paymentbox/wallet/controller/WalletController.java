package com.example.paymentbox.wallet.controller;

import com.example.paymentbox.wallet.dto.WalletDto;
import com.example.paymentbox.wallet.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/wallets")
@RequiredArgsConstructor
public class WalletController {

    private final WalletService walletService;

    @GetMapping("/{userId}")
    public ResponseEntity<WalletDto> getWallet(@PathVariable String userId) {
        return ResponseEntity.ok(walletService.getWallet(userId));
    }

    @PostMapping("/{userId}/topup")
    public ResponseEntity<WalletDto> topUp(
            @PathVariable String userId,
            @Valid @RequestBody TopUpRequest request
    ) {
        return ResponseEntity.ok(walletService.topUp(userId, request));
    }

    @PostMapping("/{userId}/debit")
    public ResponseEntity<WalletDto> debit(
            @PathVariable String userId,
            @Valid @RequestBody DebitRequest request
    ) {
        return ResponseEntity.ok(walletService.debit(userId, request));
    }

    public record TopUpRequest(BigDecimal amount, String source) {}

    public record DebitRequest(BigDecimal amount, String reason) {}
}

