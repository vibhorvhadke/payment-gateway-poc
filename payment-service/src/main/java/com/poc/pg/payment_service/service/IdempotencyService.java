package com.poc.pg.payment_service.service;

import com.poc.pg.payment_service.domain.entity.IdempotencyKey;
import com.poc.pg.payment_service.domain.enums.IdempotencyStatus;
import com.poc.pg.payment_service.exception.ApiException;
import com.poc.pg.payment_service.repository.IdempotencyKeyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.function.Supplier;

@Slf4j
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    public static final String HEADER = "Idempotency-Key";
    private static final Duration TTL = Duration.ofHours(24);
    private static final int MAX_KEY_LENGTH = 100;

    private final IdempotencyKeyRepository repository;
    private final MerchantService merchantService;
    private final TransactionTemplate transactionTemplate;
    private final JsonMapper jsonMapper;

    /**
     * Runs the action at most once per (merchant, idempotency key).
     * Repeated requests get the stored response instead of re-running the action.
     */
    public <T> ResponseEntity<?> execute(String merchantId,
                                         String idemKey,
                                         String requestPath,
                                         Object requestBody,
                                         Supplier<ResponseEntity<T>> action) {

        // No key -> normal processing
        if (idemKey == null || idemKey.isBlank()) {
            return action.get();
        }
        if (idemKey.length() > MAX_KEY_LENGTH) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "BAD_REQUEST_ERROR",
                    HEADER + " must be at most " + MAX_KEY_LENGTH + " characters");
        }
        merchantService.getActiveMerchant(merchantId);

        String requestHash = sha256(requestPath + "|" + jsonMapper.writeValueAsString(requestBody));

        // 1. Claim the key. The unique constraint lets only ONE request win.
        try {
            transactionTemplate.executeWithoutResult(tx -> {
                IdempotencyKey key = new IdempotencyKey();
                key.setMerchantId(merchantId);
                key.setIdemKey(idemKey);
                key.setRequestPath(requestPath);
                key.setRequestHash(requestHash);
                key.setStatus(IdempotencyStatus.IN_PROGRESS);
                key.setExpiresAt(Instant.now().plus(TTL));
                repository.saveAndFlush(key);
            });
        } catch (DataIntegrityViolationException e) {
            return handleExistingKey(merchantId, idemKey, requestHash);
        }

        // 2. Run the real business logic
        ResponseEntity<T> response;
        try {
            response = action.get();
        } catch (RuntimeException e) {
            releaseKey(merchantId, idemKey);   // allow a clean retry with the same key
            throw e;
        }

        // 3. Store the response for future replays
        String responseJson = jsonMapper.writeValueAsString(response.getBody());
        transactionTemplate.executeWithoutResult(tx -> {
            IdempotencyKey key = repository.findByMerchantIdAndIdemKey(merchantId, idemKey).orElseThrow();
            key.setStatus(IdempotencyStatus.COMPLETED);
            key.setResponseStatus(response.getStatusCode().value());
            key.setResponseBody(responseJson);
        });
        return response;
    }

    private ResponseEntity<?> handleExistingKey(String merchantId, String idemKey, String requestHash) {
        IdempotencyKey existing = repository.findByMerchantIdAndIdemKey(merchantId, idemKey)
                .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT,
                        "REQUEST_IN_PROGRESS", "Please retry the request"));

        if (!existing.getRequestHash().equals(requestHash)) {
            throw new ApiException(HttpStatus.CONFLICT, "IDEMPOTENCY_KEY_REUSED",
                    "This " + HEADER + " was already used with a different request");
        }
        if (existing.getStatus() == IdempotencyStatus.IN_PROGRESS) {
            throw new ApiException(HttpStatus.CONFLICT, "REQUEST_IN_PROGRESS",
                    "A request with this " + HEADER + " is still being processed. Retry shortly.");
        }

        log.info("Idempotent replay: merchant={}, key={}", merchantId, idemKey);
        return ResponseEntity.status(existing.getResponseStatus())
                .contentType(MediaType.APPLICATION_JSON)
                .header("Idempotent-Replayed", "true")
                .body(existing.getResponseBody());
    }

    private void releaseKey(String merchantId, String idemKey) {
        transactionTemplate.executeWithoutResult(tx ->
                repository.findByMerchantIdAndIdemKey(merchantId, idemKey)
                        .ifPresent(repository::delete));
    }

    private static String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}