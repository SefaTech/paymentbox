package com.example.paymentbox.transfer.controller;

import com.example.paymentbox.transfer.dto.MoneyTransferRequestDto;
import com.example.paymentbox.transfer.dto.MoneyTransferResponseDto;
import com.example.paymentbox.transfer.service.MoneyTransferService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
public class MoneyTransferController {

    private final MoneyTransferService transferService;

    @PostMapping
    public ResponseEntity<MoneyTransferResponseDto> createTransfer(
            @Valid @RequestBody MoneyTransferRequestDto request
    ) {
        return ResponseEntity.ok(transferService.transfer(request));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<List<MoneyTransferResponseDto>> listTransfers(@PathVariable String userId) {
        return ResponseEntity.ok(transferService.listTransfersForUser(userId));
    }
}

