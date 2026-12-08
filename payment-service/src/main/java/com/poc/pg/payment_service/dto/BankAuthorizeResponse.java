package com.poc.pg.payment_service.dto;

public record BankAuthorizeResponse(
        String paymentRef,
        String bankReference,
        String status,          // APPROVED / DECLINED
        String responseCode,
        String message
) {
}