package com.poc.pg.payment_service.service;

import com.poc.pg.payment_service.domain.PaymentStateMachine;
import com.poc.pg.payment_service.domain.entity.Payment;
import com.poc.pg.payment_service.domain.entity.PaymentStatusHistory;
import com.poc.pg.payment_service.domain.enums.PaymentStatus;
import com.poc.pg.payment_service.repository.PaymentStatusHistoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * The ONLY place where a payment's status may change.
 * Must be called inside an active DB transaction.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentStatusService {

    private final PaymentStatusHistoryRepository historyRepository;

    /** Records the first status of a newly created payment. */
    public void recordInitial(Payment payment, String reason) {
        saveHistory(payment.getId(), null, payment.getStatus(), reason);
    }

    public void transition(Payment payment, PaymentStatus to, String reason) {
        PaymentStatus from = payment.getStatus();
        PaymentStateMachine.validate(from, to);   // throws if not allowed

        payment.setStatus(to);
        saveHistory(payment.getId(), from, to, reason);
        log.info("Payment {}: {} -> {} ({})", payment.getId(), from, to, reason);
    }

    private void saveHistory(String paymentId, PaymentStatus from, PaymentStatus to, String reason) {
        PaymentStatusHistory history = new PaymentStatusHistory();
        history.setPaymentId(paymentId);
        history.setFromStatus(from);
        history.setToStatus(to);
        history.setReason(reason);
        historyRepository.save(history);
    }
}