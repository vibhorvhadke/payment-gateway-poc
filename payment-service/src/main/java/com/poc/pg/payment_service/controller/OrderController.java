package com.poc.pg.payment_service.controller;

import com.poc.pg.payment_service.dto.CreateOrderRequest;
import com.poc.pg.payment_service.dto.OrderResponse;
import com.poc.pg.payment_service.service.IdempotencyService;
import com.poc.pg.payment_service.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private static final String MERCHANT_HEADER = "X-Merchant-Id";

    private final OrderService orderService;
    private final IdempotencyService idempotencyService;

    @PostMapping
    public ResponseEntity<?> createOrder(
            @RequestHeader(MERCHANT_HEADER) String merchantId,
            @RequestHeader(value = IdempotencyService.HEADER, required = false) String idemKey,
            @Valid @RequestBody CreateOrderRequest request) {

        return idempotencyService.execute(merchantId, idemKey, "POST /v1/orders", request,
                () -> ResponseEntity.status(HttpStatus.CREATED)
                        .body(orderService.createOrder(merchantId, request)));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponse> getOrder(
            @RequestHeader(MERCHANT_HEADER) String merchantId,
            @PathVariable String orderId) {

        return ResponseEntity.ok(orderService.getOrder(merchantId, orderId));
    }
}