package com.poc.pg.payment_service.domain;

import com.poc.pg.payment_service.domain.enums.PaymentStatus;
import com.poc.pg.payment_service.exception.InvalidStateTransitionException;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static com.poc.pg.payment_service.domain.enums.PaymentStatus.*;

/**
 * Single source of truth for allowed payment status changes.
 * Every status update in the system must be validated here.
 */
public final class PaymentStateMachine {

    private static final Map<PaymentStatus, Set<PaymentStatus>> ALLOWED =
            new EnumMap<>(PaymentStatus.class);

    static {
        ALLOWED.put(CREATED,            EnumSet.of(PENDING, FAILED));
        ALLOWED.put(PENDING,            EnumSet.of(AUTHORIZED, FAILED));
        ALLOWED.put(AUTHORIZED,         EnumSet.of(CAPTURED, VOIDED));
        ALLOWED.put(CAPTURED,           EnumSet.of(PARTIALLY_REFUNDED, REFUNDED));
        ALLOWED.put(PARTIALLY_REFUNDED, EnumSet.of(PARTIALLY_REFUNDED, REFUNDED));

        // Terminal states: no further transitions
        ALLOWED.put(FAILED,   EnumSet.noneOf(PaymentStatus.class));
        ALLOWED.put(VOIDED,   EnumSet.noneOf(PaymentStatus.class));
        ALLOWED.put(REFUNDED, EnumSet.noneOf(PaymentStatus.class));
    }

    private PaymentStateMachine() {
        // utility class
    }

    public static boolean canTransition(PaymentStatus from, PaymentStatus to) {
        return ALLOWED.getOrDefault(from, Collections.emptySet()).contains(to);
    }

    /** Throws InvalidStateTransitionException if the change is not allowed. */
    public static void validate(PaymentStatus from, PaymentStatus to) {
        if (!canTransition(from, to)) {
            throw new InvalidStateTransitionException(from, to);
        }
    }

    public static boolean isTerminal(PaymentStatus status) {
        return ALLOWED.getOrDefault(status, Collections.emptySet()).isEmpty();
    }
}