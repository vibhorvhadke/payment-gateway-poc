package com.poc.pg.bank.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.util.Arrays;

/**
 * Test card numbers that trigger specific bank behaviour.
 */
@Getter
@RequiredArgsConstructor
public enum CardScenario {

    APPROVE        ("4111111111111111", true,  "00", "Approved",            0),
    INSUFFICIENT   ("4000000000000002", false, "51", "Insufficient funds",  0),
    EXPIRED        ("4000000000000069", false, "54", "Expired card",        0),
    SLOW_APPROVE   ("4000000000003220", true,  "00", "Approved",            10_000),
    TIMEOUT        ("4000000000000119", true,  "00", "Approved",            30_000),
    INVALID_CARD   (null,               false, "14", "Invalid card number", 0);

    private final String cardNumber;
    private final boolean approve;
    private final String responseCode;
    private final String message;
    private final long delayMs;

    public static CardScenario fromCard(String cardNumber) {
        return Arrays.stream(values())
                .filter(s -> s.cardNumber != null && s.cardNumber.equals(cardNumber))
                .findFirst()
                .orElse(INVALID_CARD);
    }
}