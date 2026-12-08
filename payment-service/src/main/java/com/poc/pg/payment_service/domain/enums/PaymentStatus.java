package com.poc.pg.payment_service.domain.enums;

public enum PaymentStatus {
    CREATED,
    PENDING,
    AUTHORIZED,
    CAPTURED,
    FAILED,
    VOIDED,
    REFUNDED,
    PARTIALLY_REFUNDED
}