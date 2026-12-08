package com.poc.pg.payment_service.client.dto;

/**
 * Normalized result of a bank call. UNKNOWN = timeout / no reply / bank server error.
 */
public record BankOutcome(
        Result result,
        String bankReference,
        String responseCode,
        String message
) {
    public enum Result { APPROVED, DECLINED, UNKNOWN }

    public static BankOutcome approved(String bankRef, String code, String msg) {
        return new BankOutcome(Result.APPROVED, bankRef, code, msg);
    }

    public static BankOutcome declined(String bankRef, String code, String msg) {
        return new BankOutcome(Result.DECLINED, bankRef, code, msg);
    }

    public static BankOutcome unknown(String msg) {
        return new BankOutcome(Result.UNKNOWN, null, null, msg);
    }
}