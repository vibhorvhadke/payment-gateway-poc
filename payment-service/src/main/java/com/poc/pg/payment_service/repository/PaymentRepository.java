package com.poc.pg.payment_service.repository;

import com.poc.pg.payment_service.domain.entity.Payment;
import com.poc.pg.payment_service.domain.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, String> {

    Optional<Payment> findByIdAndMerchantId(String id, String merchantId);

    List<Payment> findByOrderIdOrderByCreatedAtDesc(String orderId);

    boolean existsByOrderIdAndStatusIn(String orderId, Collection<PaymentStatus> statuses);
}