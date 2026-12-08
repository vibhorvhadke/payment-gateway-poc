package com.poc.pg.payment_service.service;

import com.poc.pg.payment_service.domain.entity.Merchant;
import com.poc.pg.payment_service.domain.enums.MerchantStatus;
import com.poc.pg.payment_service.exception.ApiException;
import com.poc.pg.payment_service.repository.MerchantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MerchantService {

    private final MerchantRepository merchantRepository;

    /** Temporary merchant identification. Replaced by API key auth in Phase 4. */
    @Transactional(readOnly = true)
    public Merchant getActiveMerchant(String merchantId) {
        Merchant merchant = merchantRepository.findById(merchantId)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED,
                        "UNAUTHORIZED", "Unknown merchant"));

        if (merchant.getStatus() != MerchantStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN,
                    "MERCHANT_INACTIVE", "Merchant account is not active");
        }
        return merchant;
    }
}