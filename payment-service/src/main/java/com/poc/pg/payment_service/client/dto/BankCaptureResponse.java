package com.poc.pg.payment_service.client.dto;

public record BankCaptureResponse(
        String paymentRef,
        String bankReference,
        String status,          // CAPTURED
        Long capturedAmount,
        String message
) {
}