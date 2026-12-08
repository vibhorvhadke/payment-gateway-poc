package com.poc.pg.payment_service.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CapturePaymentRequest(

        @NotNull(message = "is required")
        @Min(value = 100, message = "must be at least 100 paise (INR 1.00)")
        Long amount
) {
}