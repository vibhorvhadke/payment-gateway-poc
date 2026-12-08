package com.poc.pg.bank.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class BankException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public BankException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }
}