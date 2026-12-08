package com.poc.pg.payment_service.client.dto;

public record BankCaptureRequest(
        String bankReference,
        Long amount
) {
}