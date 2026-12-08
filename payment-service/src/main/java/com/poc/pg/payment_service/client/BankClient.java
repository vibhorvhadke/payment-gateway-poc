package com.poc.pg.payment_service.client;

import com.poc.pg.payment_service.client.dto.*;
import com.poc.pg.payment_service.client.dto.BankAuthorizeRequest;
import com.poc.pg.payment_service.client.dto.BankAuthorizeResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;

@Slf4j
@Component
public class BankClient {

    private final RestClient restClient;

    public BankClient(@Value("${bank.base-url}") String baseUrl,
                      @Value("${bank.connect-timeout-ms}") long connectTimeoutMs,
                      @Value("${bank.read-timeout-ms}") long readTimeoutMs) {

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(connectTimeoutMs));
        factory.setReadTimeout(Duration.ofMillis(readTimeoutMs));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    /** Never throws for communication problems: returns UNKNOWN instead. */
    public BankOutcome authorize(BankAuthorizeRequest request) {
        try {
            BankAuthorizeResponse response = restClient.post()
                    .uri("/bank/v1/authorize")
                    .body(request)
                    .retrieve()
                    .body(BankAuthorizeResponse.class);

            if (response == null) {
                return BankOutcome.unknown("Empty response from bank");
            }
            log.info("Bank authorize reply: paymentRef={}, status={}, code={}",
                    response.paymentRef(), response.status(), response.responseCode());

            if ("APPROVED".equals(response.status())) {
                return BankOutcome.approved(response.bankReference(), response.responseCode(), response.message());
            }
            return BankOutcome.declined(response.bankReference(), response.responseCode(), response.message());

        } catch (RestClientException e) {
            return handleFailure("authorize", request.paymentRef(), e);
        }
    }

    /** APPROVED = captured, DECLINED = bank refused, UNKNOWN = no reliable reply. */
    public BankOutcome capture(String bankReference, Long amount) {
        try {
            BankCaptureResponse response = restClient.post()
                    .uri("/bank/v1/capture")
                    .body(new BankCaptureRequest(bankReference, amount))
                    .retrieve()
                    .body(BankCaptureResponse.class);

            if (response == null) {
                return BankOutcome.unknown("Empty response from bank");
            }
            log.info("Bank capture reply: bankRef={}, status={}", bankReference, response.status());

            if ("CAPTURED".equals(response.status())) {
                return BankOutcome.approved(response.bankReference(), "00", "Captured");
            }
            return BankOutcome.declined(response.bankReference(), "CAPTURE_FAILED",
                    "Bank returned status " + response.status());

        } catch (RestClientException e) {
            return handleFailure("capture", bankReference, e);
        }
    }

    /**
     * Shared error mapping.
     * 4xx = bank definitely rejected it.  Anything else = outcome UNKNOWN (never assume failure).
     */
    private BankOutcome handleFailure(String operation, String ref, RestClientException e) {
        if (e instanceof HttpClientErrorException clientError) {
            log.warn("Bank {} rejected for ref={}: {} {}", operation, ref,
                    clientError.getStatusCode(), clientError.getResponseBodyAsString());
            return BankOutcome.declined(null, "BANK_REJECTED", clientError.getResponseBodyAsString());
        }
        if (e instanceof HttpServerErrorException serverError) {
            log.warn("Bank {} server error for ref={}: {}", operation, ref, serverError.getStatusCode());
            return BankOutcome.unknown("Bank server error");
        }
        // Timeout, connection refused, read failure, etc.
        log.warn("Bank {} failed for ref={}: {}", operation, ref, e.getMessage());
        return BankOutcome.unknown("Bank did not respond reliably");
    }
}