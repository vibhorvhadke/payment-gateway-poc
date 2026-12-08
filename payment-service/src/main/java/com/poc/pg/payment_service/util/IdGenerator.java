package com.poc.pg.payment_service.util;

import java.security.SecureRandom;

/**
 * Generates readable, prefixed IDs like order_8fK2mQ9xLp3TzA (Razorpay/Stripe style).
 */
public final class IdGenerator {

    private static final char[] ALPHABET =
            "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int RANDOM_LENGTH = 14;

    private IdGenerator() {
    }

    public static String newId(String prefix) {
        StringBuilder sb = new StringBuilder(prefix).append('_');
        for (int i = 0; i < RANDOM_LENGTH; i++) {
            sb.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
        }
        return sb.toString();
    }
}