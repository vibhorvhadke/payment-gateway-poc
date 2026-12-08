package com.poc.pg.payment_service.client.dto;

public record BankAuthorizeRequest(
        String paymentRef,
        Long amount,
        String currency,
        String cardNumber,
        Integer expiryMonth,
        Integer expiryYear,
        String cvv
) {
    /** Never print card data, even by accident in logs. */
    @Override
    public String toString() {
        return "BankAuthorizeRequest[paymentRef=" + paymentRef + ", amount=" + amount + "]";
    }
}