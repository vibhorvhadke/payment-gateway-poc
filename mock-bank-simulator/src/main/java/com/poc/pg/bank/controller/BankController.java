package com.poc.pg.bank.controller;

import com.poc.pg.bank.dto.AuthorizeRequest;
import com.poc.pg.bank.dto.AuthorizeResponse;
import com.poc.pg.bank.dto.CaptureRequest;
import com.poc.pg.bank.model.BankTransaction;
import com.poc.pg.bank.service.BankService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/bank/v1")
@RequiredArgsConstructor
public class BankController {

    private final BankService bankService;

    @PostMapping("/authorize")
    public ResponseEntity<AuthorizeResponse> authorize(@Valid @RequestBody AuthorizeRequest request) {
        return ResponseEntity.ok(AuthorizeResponse.from(bankService.authorize(request)));
    }

    @PostMapping("/capture")
    public ResponseEntity<BankTransaction> capture(@Valid @RequestBody CaptureRequest request) {
        return ResponseEntity.ok(bankService.capture(request));
    }

    /** Status enquiry: used by the gateway to resolve PENDING payments after a timeout. */
    @GetMapping("/transactions/{paymentRef}")
    public ResponseEntity<BankTransaction> getTransaction(@PathVariable String paymentRef) {
        return ResponseEntity.ok(bankService.getByPaymentRef(paymentRef));
    }
}