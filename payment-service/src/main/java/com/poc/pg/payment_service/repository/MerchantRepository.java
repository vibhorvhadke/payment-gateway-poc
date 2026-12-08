package com.poc.pg.payment_service.repository;

import com.poc.pg.payment_service.domain.entity.Merchant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MerchantRepository extends JpaRepository<Merchant, String> {

    Optional<Merchant> findByApiKeyId(String apiKeyId);
}