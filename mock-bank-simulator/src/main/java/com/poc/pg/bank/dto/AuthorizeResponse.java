package com.poc.pg.bank.dto;

import com.poc.pg.bank.model.BankTransaction;
import com.poc.pg.bank.model.BankTxnStatus;

public record AuthorizeResponse(
        String paymentRef,
        String bankReference,
        BankTxnStatus status,
        String responseCode,
        String message
) {
    public static AuthorizeResponse from(BankTransaction txn) {
        return new AuthorizeResponse(txn.getPaymentRef(), txn.getBankReference(),
                txn.getStatus(), txn.getResponseCode(), txn.getMessage());
    }
}