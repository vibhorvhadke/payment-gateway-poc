package com.poc.pg.payment_service.controller;

import com.poc.pg.payment_service.domain.enums.PaymentStatus;
import com.poc.pg.payment_service.dto.CapturePaymentRequest;
import com.poc.pg.payment_service.dto.CreatePaymentRequest;
import com.poc.pg.payment_service.dto.PaymentResponse;
import com.poc.pg.payment_service.service.IdempotencyService;
import com.poc.pg.payment_service.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private static final String MERCHANT_HEADER = "X-Merchant-Id";

    private final PaymentService paymentService;
    private final IdempotencyService idempotencyService;

    @PostMapping
    public ResponseEntity<?> createPayment(
            @RequestHeader(MERCHANT_HEADER) String merchantId,
            @RequestHeader(value = IdempotencyService.HEADER, required = false) String idemKey,
            @Valid @RequestBody CreatePaymentRequest request) {

        return idempotencyService.execute(merchantId, idemKey, "POST /v1/payments", request, () -> {
            PaymentResponse response = paymentService.createPayment(merchantId, request);
            // 202 = result not known yet; 201 = final bank decision received
            HttpStatus status = response.status() == PaymentStatus.PENDING
                    ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
            return ResponseEntity.status(status).body(response);
        });
    }

    @GetMapping("/{paymentId}")
    public ResponseEntity<PaymentResponse> getPayment(
            @RequestHeader(MERCHANT_HEADER) String merchantId,
            @PathVariable String paymentId) {

        return ResponseEntity.ok(paymentService.getPayment(merchantId, paymentId));
    }

    @PostMapping("/{paymentId}/capture")
    public ResponseEntity<?> capturePayment(
            @RequestHeader(MERCHANT_HEADER) String merchantId,
            @RequestHeader(value = IdempotencyService.HEADER, required = false) String idemKey,
            @PathVariable String paymentId,
            @Valid @RequestBody CapturePaymentRequest request) {

        return idempotencyService.execute(merchantId, idemKey,
                "POST /v1/payments/" + paymentId + "/capture", request,
                () -> ResponseEntity.ok(paymentService.capturePayment(merchantId, paymentId, request)));
    }
}