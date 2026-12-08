package com.poc.pg.payment_service.dto;

/** Error format: {"error": {"code": "...", "description": "..."}} */
public record ErrorResponse(Error error) {

    public record Error(String code, String description) {
    }

    public static ErrorResponse of(String code, String description) {
        return new ErrorResponse(new Error(code, description));
    }
}