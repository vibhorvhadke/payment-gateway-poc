package com.poc.pg.payment_service.dto;

import com.poc.pg.payment_service.domain.entity.Payment;
import com.poc.pg.payment_service.domain.enums.PaymentMethod;
import com.poc.pg.payment_service.domain.enums.PaymentStatus;

import java.time.Instant;

public record PaymentResponse(
        String id,
        String entity,
        String orderId,
        Long amount,
        String currency,
        PaymentStatus status,
        PaymentMethod method,
        String cardLast4,
        String cardNetwork,
        String bankReference,
        Long capturedAmount,
        String errorCode,
        String errorDescription,
        Instant createdAt
) {
    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(
                p.getId(), "payment", p.getOrderId(), p.getAmount(), p.getCurrency(),
                p.getStatus(), p.getMethod(), p.getCardLast4(), p.getCardNetwork(),
                p.getBankReference(), p.getCapturedAmount(),
                p.getErrorCode(), p.getErrorDescription(), p.getCreatedAt());
    }
}