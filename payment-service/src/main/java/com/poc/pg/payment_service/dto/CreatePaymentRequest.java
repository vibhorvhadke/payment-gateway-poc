package com.poc.pg.payment_service.dto;

import com.poc.pg.payment_service.domain.enums.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public record CreatePaymentRequest(

        @NotBlank(message = "is required")
        String orderId,

        @NotNull(message = "is required")
        PaymentMethod method,

        @NotNull(message = "is required")
        @Valid
        CardDetails card
) {
    public record CardDetails(

            @NotBlank(message = "is required")
            @Pattern(regexp = "\\d{12,19}", message = "must be 12 to 19 digits")
            String number,

            @NotNull(message = "is required")
            @Min(value = 1, message = "must be 1-12") @Max(value = 12, message = "must be 1-12")
            Integer expiryMonth,

            @NotNull(message = "is required")
            Integer expiryYear,

            @NotBlank(message = "is required")
            @Pattern(regexp = "\\d{3,4}", message = "must be 3 or 4 digits")
            String cvv
    ) {
        /** Mask card data: records print all fields by default. */
        @Override
        public String toString() {
            String last4 = number != null && number.length() >= 4
                    ? number.substring(number.length() - 4) : "????";
            return "CardDetails[number=****" + last4 + ", cvv=***]";
        }
    }
}