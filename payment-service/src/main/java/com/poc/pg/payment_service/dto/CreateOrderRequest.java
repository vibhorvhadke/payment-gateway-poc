package com.poc.pg.payment_service.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateOrderRequest(

        @NotNull(message = "is required")
        @Min(value = 100, message = "must be at least 100 paise (INR 1.00)")
        Long amount,

        @NotBlank(message = "is required")
        @Pattern(regexp = "INR", message = "only INR is supported")
        String currency,

        @Size(max = 100, message = "must be at most 100 characters")
        String receipt
) {
}