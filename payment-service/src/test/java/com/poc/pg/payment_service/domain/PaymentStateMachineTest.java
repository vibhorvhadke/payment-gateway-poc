package com.poc.pg.payment_service.domain;

import com.poc.pg.payment_service.domain.enums.PaymentStatus;
import com.poc.pg.payment_service.exception.InvalidStateTransitionException;
import org.junit.jupiter.api.Test;

import static com.poc.pg.payment_service.domain.enums.PaymentStatus.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PaymentStateMachineTest {

    @Test
    void happyPath_isAllowed() {
        assertThat(PaymentStateMachine.canTransition(CREATED, PENDING)).isTrue();
        assertThat(PaymentStateMachine.canTransition(PENDING, AUTHORIZED)).isTrue();
        assertThat(PaymentStateMachine.canTransition(AUTHORIZED, CAPTURED)).isTrue();
        assertThat(PaymentStateMachine.canTransition(CAPTURED, REFUNDED)).isTrue();
    }

    @Test
    void failedPayment_cannotBeCaptured() {
        assertThatThrownBy(() -> PaymentStateMachine.validate(FAILED, CAPTURED))
                .isInstanceOf(InvalidStateTransitionException.class)
                .hasMessageContaining("FAILED -> CAPTURED");
    }

    @Test
    void capturedPayment_cannotFail() {
        assertThat(PaymentStateMachine.canTransition(CAPTURED, FAILED)).isFalse();
    }

    @Test
    void cannotSkipAuthorization() {
        assertThat(PaymentStateMachine.canTransition(PENDING, CAPTURED)).isFalse();
    }

    @Test
    void refundOnlyAfterCapture() {
        assertThat(PaymentStateMachine.canTransition(AUTHORIZED, REFUNDED)).isFalse();
        assertThat(PaymentStateMachine.canTransition(CAPTURED, PARTIALLY_REFUNDED)).isTrue();
        assertThat(PaymentStateMachine.canTransition(PARTIALLY_REFUNDED, REFUNDED)).isTrue();
    }

    @Test
    void terminalStates_allowNothing() {
        for (PaymentStatus to : PaymentStatus.values()) {
            assertThat(PaymentStateMachine.canTransition(FAILED, to)).isFalse();
            assertThat(PaymentStateMachine.canTransition(VOIDED, to)).isFalse();
            assertThat(PaymentStateMachine.canTransition(REFUNDED, to)).isFalse();
        }
        assertThat(PaymentStateMachine.isTerminal(FAILED)).isTrue();
        assertThat(PaymentStateMachine.isTerminal(CAPTURED)).isFalse();
    }
}