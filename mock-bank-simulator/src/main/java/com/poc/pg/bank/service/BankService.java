package com.poc.pg.bank.service;

import com.poc.pg.bank.dto.AuthorizeRequest;
import com.poc.pg.bank.dto.CaptureRequest;
import com.poc.pg.bank.exception.BankException;
import com.poc.pg.bank.model.BankTransaction;
import com.poc.pg.bank.model.BankTxnStatus;
import com.poc.pg.bank.model.CardScenario;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
public class BankService {

    // In-memory stores (cleared on restart)
    private final Map<String, BankTransaction> byPaymentRef = new ConcurrentHashMap<>();
    private final Map<String, BankTransaction> byBankRef = new ConcurrentHashMap<>();

    public BankTransaction authorize(AuthorizeRequest req) {
        String last4 = req.cardNumber().substring(req.cardNumber().length() - 4);

        // Idempotent: if the gateway retries the same paymentRef, return the original result
        BankTransaction existing = byPaymentRef.get(req.paymentRef());
        if (existing != null) {
            log.info("Duplicate authorize for paymentRef={}, returning existing result", req.paymentRef());
            return existing;
        }

        CardScenario scenario = CardScenario.fromCard(req.cardNumber());
        log.info("Authorize: paymentRef={}, card=****{}, amount={}, scenario={}",
                req.paymentRef(), last4, req.amount(), scenario);

        BankTransaction txn = new BankTransaction();
        txn.setPaymentRef(req.paymentRef());
        txn.setBankReference(newBankReference());
        txn.setAmount(req.amount());
        txn.setCurrency(req.currency());
        txn.setCardLast4(last4);
        txn.setStatus(scenario.isApprove() ? BankTxnStatus.APPROVED : BankTxnStatus.DECLINED);
        txn.setResponseCode(scenario.getResponseCode());
        txn.setMessage(scenario.getMessage());
        txn.setCreatedAt(Instant.now());
        txn.setUpdatedAt(Instant.now());

        // Store BEFORE the delay: the bank has processed it even if the reply is late.
        // This is what makes the status enquiry API useful after a timeout.
        byPaymentRef.put(txn.getPaymentRef(), txn);
        byBankRef.put(txn.getBankReference(), txn);

        simulateDelay(scenario.getDelayMs());
        return txn;
    }

    public BankTransaction capture(CaptureRequest req) {
        BankTransaction txn = byBankRef.get(req.bankReference());
        if (txn == null) {
            throw new BankException(HttpStatus.NOT_FOUND, "TXN_NOT_FOUND",
                    "No transaction for bankReference " + req.bankReference());
        }

        // Idempotent: capturing an already captured transaction returns it as-is
        if (txn.getStatus() == BankTxnStatus.CAPTURED) {
            return txn;
        }
        if (txn.getStatus() != BankTxnStatus.APPROVED) {
            throw new BankException(HttpStatus.CONFLICT, "NOT_CAPTURABLE",
                    "Transaction is " + txn.getStatus() + ", cannot capture");
        }
        if (req.amount() > txn.getAmount()) {
            throw new BankException(HttpStatus.BAD_REQUEST, "AMOUNT_EXCEEDS_AUTH",
                    "Capture amount exceeds authorized amount");
        }

        txn.setCapturedAmount(req.amount());
        txn.setStatus(BankTxnStatus.CAPTURED);
        txn.setUpdatedAt(Instant.now());
        log.info("Captured: bankRef={}, amount={}", txn.getBankReference(), req.amount());
        return txn;
    }

    public BankTransaction getByPaymentRef(String paymentRef) {
        BankTransaction txn = byPaymentRef.get(paymentRef);
        if (txn == null) {
            throw new BankException(HttpStatus.NOT_FOUND, "TXN_NOT_FOUND",
                    "No transaction for paymentRef " + paymentRef);
        }
        return txn;
    }

    private String newBankReference() {
        return "BNK" + System.currentTimeMillis()
                + ThreadLocalRandom.current().nextInt(1000, 9999);
    }

    private void simulateDelay(long delayMs) {
        if (delayMs <= 0) return;
        log.info("Simulating bank delay of {} ms", delayMs);
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}