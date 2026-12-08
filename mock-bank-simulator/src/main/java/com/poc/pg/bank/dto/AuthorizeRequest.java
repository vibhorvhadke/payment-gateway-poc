package com.poc.pg.bank.dto;

import jakarta.validation.constraints.*;

public record AuthorizeRequest(

        @NotBlank String paymentRef,

        @NotNull @Positive Long amount,

        @NotBlank String currency,

        @NotBlank
        @Pattern(regexp = "\\d{12,19}", message = "must be 12 to 19 digits")
        String cardNumber,

        @NotNull @Min(1) @Max(12) Integer expiryMonth,

        @NotNull @Min(2024) Integer expiryYear,

        @NotBlank
        @Pattern(regexp = "\\d{3,4}", message = "must be 3 or 4 digits")
        String cvv
) {
}