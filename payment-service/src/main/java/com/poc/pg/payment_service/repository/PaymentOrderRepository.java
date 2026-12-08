package com.poc.pg.payment_service.repository;

import com.poc.pg.payment_service.domain.entity.PaymentOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PaymentOrderRepository extends JpaRepository<PaymentOrder, String> {

    Optional<PaymentOrder> findByIdAndMerchantId(String id, String merchantId);

    boolean existsByMerchantIdAndReceipt(String merchantId, String receipt);
}