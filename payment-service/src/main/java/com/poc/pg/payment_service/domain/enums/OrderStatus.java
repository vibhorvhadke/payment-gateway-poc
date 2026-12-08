package com.poc.pg.payment_service.domain.enums;

public enum OrderStatus {
    CREATED,     // order created, no payment attempt yet
    ATTEMPTED,   // at least one payment attempt made
    PAID         // a payment against this order was captured
}