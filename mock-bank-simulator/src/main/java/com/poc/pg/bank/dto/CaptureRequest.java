package com.poc.pg.bank.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CaptureRequest(
        @NotBlank String bankReference,
        @NotNull @Positive Long amount
) {
}