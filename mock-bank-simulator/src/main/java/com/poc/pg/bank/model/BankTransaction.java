package com.poc.pg.bank.model;

import lombok.Getter;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
public class BankTransaction {

    private String paymentRef;      // payment ID sent by the gateway (pay_xxx)
    private String bankReference;   // bank's own reference (BNK...)
    private Long amount;
    private Long capturedAmount = 0L;
    private String currency;
    private String cardLast4;
    private BankTxnStatus status;
    private String responseCode;
    private String message;
    private Instant createdAt;
    private Instant updatedAt;
}