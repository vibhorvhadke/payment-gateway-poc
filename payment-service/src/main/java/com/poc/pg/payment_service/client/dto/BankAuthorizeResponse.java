package com.poc.pg.payment_service.client.dto;

public record BankAuthorizeResponse(
        String paymentRef,
        String bankReference,
        String status,          // APPROVED / DECLINED
        String responseCode,
        String message
) {
}