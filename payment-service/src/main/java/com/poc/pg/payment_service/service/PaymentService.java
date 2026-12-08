package com.poc.pg.payment_service.service;

import com.poc.pg.payment_service.client.BankClient;
import com.poc.pg.payment_service.client.dto.BankAuthorizeRequest;
import com.poc.pg.payment_service.client.dto.BankOutcome;
import com.poc.pg.payment_service.domain.entity.Payment;
import com.poc.pg.payment_service.domain.entity.PaymentOrder;
import com.poc.pg.payment_service.domain.enums.OrderStatus;
import com.poc.pg.payment_service.domain.enums.PaymentStatus;
import com.poc.pg.payment_service.dto.CreatePaymentRequest;
import com.poc.pg.payment_service.dto.PaymentResponse;
import com.poc.pg.payment_service.exception.ApiException;
import com.poc.pg.payment_service.repository.PaymentOrderRepository;
import com.poc.pg.payment_service.repository.PaymentRepository;
import com.poc.pg.payment_service.util.IdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import com.poc.pg.payment_service.dto.CapturePaymentRequest;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

import static com.poc.pg.payment_service.domain.enums.PaymentStatus.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    /** An order may have only one payment in these states at a time. */
    private static final Set<PaymentStatus> ACTIVE_STATUSES = EnumSet.of(PENDING, AUTHORIZED, CAPTURED);

    private final PaymentRepository paymentRepository;
    private final PaymentOrderRepository orderRepository;
    private final MerchantService merchantService;
    private final PaymentStatusService statusService;
    private final BankClient bankClient;
    private final TransactionTemplate transactionTemplate;

    public PaymentResponse createPayment(String merchantId, CreatePaymentRequest request) {
        merchantService.getActiveMerchant(merchantId);

        // ---- DB transaction 1: create payment as PENDING and commit ----
        Payment payment = transactionTemplate.execute(tx -> createPendingPayment(merchantId, request));

        // ---- Bank call: NO DB transaction open ----
        CreatePaymentRequest.CardDetails card = request.card();
        BankOutcome outcome = bankClient.authorize(new BankAuthorizeRequest(
                payment.getId(), payment.getAmount(), payment.getCurrency(),
                card.number(), card.expiryMonth(), card.expiryYear(), card.cvv()));

        // ---- DB transaction 2: apply the bank result ----
        return transactionTemplate.execute(tx -> applyBankOutcome(payment.getId(), outcome));
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPayment(String merchantId, String paymentId) {
        merchantService.getActiveMerchant(merchantId);
        return paymentRepository.findByIdAndMerchantId(paymentId, merchantId)
                .map(PaymentResponse::from)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "PAYMENT_NOT_FOUND", "Payment not found: " + paymentId));
    }
    public PaymentResponse capturePayment(String merchantId, String paymentId, CapturePaymentRequest request) {
        merchantService.getActiveMerchant(merchantId);

        // ---- DB transaction 1: validate ----
        Payment payment = transactionTemplate.execute(tx ->
                loadForCapture(merchantId, paymentId, request.amount()));

        // Idempotent: already captured with the same amount -> return as-is
        if (payment.getStatus() == CAPTURED) {
            log.info("Payment {} already captured, returning existing result", paymentId);
            return PaymentResponse.from(payment);
        }

        // ---- Bank call: NO DB transaction open ----
        BankOutcome outcome = bankClient.capture(payment.getBankReference(), request.amount());

        switch (outcome.result()) {
            case DECLINED -> throw new ApiException(HttpStatus.CONFLICT, "BANK_CAPTURE_REJECTED",
                    "Bank rejected the capture: " + outcome.message());
            case UNKNOWN -> throw new ApiException(HttpStatus.BAD_GATEWAY, "BANK_UNAVAILABLE",
                    "Capture outcome unknown. It is safe to retry this request.");
            case APPROVED -> { /* continue below */ }
        }

        // ---- DB transaction 2: mark CAPTURED and order PAID ----
        return transactionTemplate.execute(tx -> applyCapture(paymentId, request.amount()));
    }

    private Payment loadForCapture(String merchantId, String paymentId, Long amount) {
        Payment payment = paymentRepository.findByIdAndMerchantId(paymentId, merchantId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "PAYMENT_NOT_FOUND", "Payment not found: " + paymentId));

        if (payment.getStatus() == CAPTURED) {
            if (!payment.getCapturedAmount().equals(amount)) {
                throw new ApiException(HttpStatus.CONFLICT, "ALREADY_CAPTURED",
                        "Payment already captured with a different amount");
            }
            return payment;
        }
        if (payment.getStatus() != AUTHORIZED) {
            throw new ApiException(HttpStatus.CONFLICT, "PAYMENT_NOT_CAPTURABLE",
                    "Payment is " + payment.getStatus() + "; only AUTHORIZED payments can be captured");
        }
        if (!payment.getAmount().equals(amount)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CAPTURE_AMOUNT_MISMATCH",
                    "Capture amount " + amount + " must equal authorized amount " + payment.getAmount());
        }
        return payment;
    }

    private PaymentResponse applyCapture(String paymentId, Long amount) {
        // Re-read inside the new transaction: fresh data + fresh @Version
        Payment payment = paymentRepository.findById(paymentId).orElseThrow();

        if (payment.getStatus() == CAPTURED) {
            return PaymentResponse.from(payment);   // a parallel request finished first
        }

        payment.setCapturedAmount(amount);
        payment.setCapturedAt(Instant.now());
        statusService.transition(payment, CAPTURED, "Captured by merchant");

        PaymentOrder order = orderRepository.findById(payment.getOrderId()).orElseThrow();
        order.setStatus(OrderStatus.PAID);

        return PaymentResponse.from(payment);
    }

    // ------------------------------------------------------------------

    private Payment createPendingPayment(String merchantId, CreatePaymentRequest request) {
        PaymentOrder order = orderRepository.findByIdAndMerchantId(request.orderId(), merchantId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "ORDER_NOT_FOUND", "Order not found: " + request.orderId()));

        if (order.getStatus() == OrderStatus.PAID) {
            throw new ApiException(HttpStatus.CONFLICT, "ORDER_ALREADY_PAID",
                    "Order " + order.getId() + " is already paid");
        }
        if (paymentRepository.existsByOrderIdAndStatusIn(order.getId(), ACTIVE_STATUSES)) {
            throw new ApiException(HttpStatus.CONFLICT, "ORDER_HAS_ACTIVE_PAYMENT",
                    "Order " + order.getId() + " already has a payment in progress or authorized");
        }

        String cardNumber = request.card().number();

        Payment payment = new Payment();
        payment.setId(IdGenerator.newId("pay"));
        payment.setOrderId(order.getId());
        payment.setMerchantId(merchantId);
        payment.setAmount(order.getAmount());          // amount ALWAYS from the order
        payment.setCurrency(order.getCurrency());
        payment.setMethod(request.method());
        payment.setCardLast4(cardNumber.substring(cardNumber.length() - 4));
        payment.setCardNetwork(detectNetwork(cardNumber));
        payment.setStatus(CREATED);

        paymentRepository.saveAndFlush(payment);       // payment row must exist before history rows
        statusService.recordInitial(payment, "Payment created");
        statusService.transition(payment, PENDING, "Sent to bank for authorization");

        if (order.getStatus() == OrderStatus.CREATED) {
            order.setStatus(OrderStatus.ATTEMPTED);
        }
        return payment;
    }

    private PaymentResponse applyBankOutcome(String paymentId, BankOutcome outcome) {
        Payment payment = paymentRepository.findById(paymentId).orElseThrow();

        switch (outcome.result()) {
            case APPROVED -> {
                payment.setBankReference(outcome.bankReference());
                payment.setAuthorizedAt(Instant.now());
                statusService.transition(payment, AUTHORIZED, "Approved by bank");
            }
            case DECLINED -> {
                payment.setBankReference(outcome.bankReference());
                payment.setErrorCode(outcome.responseCode());
                payment.setErrorDescription(outcome.message());
                statusService.transition(payment, FAILED, "Declined by bank: " + outcome.message());
            }
            case UNKNOWN -> log.warn("Payment {} left PENDING: {}", paymentId, outcome.message());
        }
        return PaymentResponse.from(payment);
    }

    private static String detectNetwork(String cardNumber) {
        if (cardNumber.startsWith("4")) return "VISA";
        if (cardNumber.matches("^(5[1-5]|2[2-7]).*")) return "MASTERCARD";
        if (cardNumber.matches("^(60|65|81|82|508).*")) return "RUPAY";
        return "UNKNOWN";
    }
}