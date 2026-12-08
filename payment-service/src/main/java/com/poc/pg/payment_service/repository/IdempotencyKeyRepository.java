package com.poc.pg.payment_service.repository;

import com.poc.pg.payment_service.domain.entity.IdempotencyKey;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, Long> {

    Optional<IdempotencyKey> findByMerchantIdAndIdemKey(String merchantId, String idemKey);
}