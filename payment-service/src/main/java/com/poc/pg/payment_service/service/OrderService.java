package com.poc.pg.payment_service.service;

import com.poc.pg.payment_service.domain.entity.PaymentOrder;
import com.poc.pg.payment_service.domain.enums.OrderStatus;
import com.poc.pg.payment_service.dto.CreateOrderRequest;
import com.poc.pg.payment_service.dto.OrderResponse;
import com.poc.pg.payment_service.exception.ApiException;
import com.poc.pg.payment_service.repository.PaymentOrderRepository;
import com.poc.pg.payment_service.util.IdGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final PaymentOrderRepository orderRepository;
    private final MerchantService merchantService;

    @Transactional
    public OrderResponse createOrder(String merchantId, CreateOrderRequest request) {
        merchantService.getActiveMerchant(merchantId);

        if (request.receipt() != null
                && orderRepository.existsByMerchantIdAndReceipt(merchantId, request.receipt())) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_RECEIPT",
                    "An order with receipt '" + request.receipt() + "' already exists");
        }

        PaymentOrder order = new PaymentOrder();
        order.setId(IdGenerator.newId("order"));
        order.setMerchantId(merchantId);
        order.setAmount(request.amount());
        order.setCurrency(request.currency());
        order.setReceipt(request.receipt());
        order.setStatus(OrderStatus.CREATED);

        // Use the returned instance: save() may return a different (merged) object
        PaymentOrder saved = orderRepository.save(order);
        log.info("Order created: id={}, merchant={}, amount={}", saved.getId(), merchantId, saved.getAmount());

        return OrderResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(String merchantId, String orderId) {
        merchantService.getActiveMerchant(merchantId);

        return orderRepository.findByIdAndMerchantId(orderId, merchantId)
                .map(OrderResponse::from)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "ORDER_NOT_FOUND", "Order not found: " + orderId));
    }
}