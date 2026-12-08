package com.poc.pg.payment_service.dto;

import com.poc.pg.payment_service.domain.entity.PaymentOrder;
import com.poc.pg.payment_service.domain.enums.OrderStatus;

import java.time.Instant;

public record OrderResponse(
        String id,
        String entity,
        Long amount,
        String currency,
        String receipt,
        OrderStatus status,
        Instant createdAt
) {
    public static OrderResponse from(PaymentOrder order) {
        return new OrderResponse(
                order.getId(),
                "order",
                order.getAmount(),
                order.getCurrency(),
                order.getReceipt(),
                order.getStatus(),
                order.getCreatedAt()
        );
    }
}