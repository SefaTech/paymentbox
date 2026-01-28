package com.example.paymentbox.fraud.controller;

import com.example.paymentbox.fraud.dto.FraudCheckRequestDto;
import com.example.paymentbox.fraud.dto.FraudCheckResponseDto;
import com.example.paymentbox.fraud.service.FraudDetectionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/fraud")
@RequiredArgsConstructor
public class FraudDetectionController {

    private final FraudDetectionService fraudDetectionService;

    @PostMapping("/check")
    public ResponseEntity<FraudCheckResponseDto> checkFraud(
            @RequestBody FraudCheckRequestDto request,
            HttpServletRequest httpRequest
    ) {
        // IP ve User-Agent bilgilerini ekle
        FraudCheckRequestDto enrichedRequest = new FraudCheckRequestDto(
                request.userId(),
                request.eventType(),
                request.amount(),
                request.targetUserId(),
                httpRequest.getRemoteAddr(),
                httpRequest.getHeader("User-Agent")
        );

        return ResponseEntity.ok(fraudDetectionService.checkFraud(enrichedRequest));
    }
}
