package com.poc.pg.payment_service.exception;

import com.poc.pg.payment_service.domain.enums.PaymentStatus;
import lombok.Getter;

@Getter
public class InvalidStateTransitionException extends RuntimeException {

    private final PaymentStatus from;
    private final PaymentStatus to;

    public InvalidStateTransitionException(PaymentStatus from, PaymentStatus to) {
        super("Invalid payment state transition: " + from + " -> " + to);
        this.from = from;
        this.to = to;
    }
}