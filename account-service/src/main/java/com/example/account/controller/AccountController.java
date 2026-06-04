package com.example.account.controller;

import com.example.account.dto.*;
import com.example.account.service.AccountLedgerService;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
public class AccountController {
    private final AccountLedgerService service;
    private final MeterRegistry meter;

    public AccountController(AccountLedgerService s, MeterRegistry m) {
        this.service = s;
        this.meter = m;
    }

    @PostMapping("/accounts/{accountId}/transactions")
    public Map<String, String> apply(@PathVariable("accountId") String accountId, @Valid @RequestBody TransactionRequest req) {
        meter.counter("account.transactions.applied", "endpoint", "POST /accounts/{id}/transactions").increment();
        service.apply(accountId, req);
        return Map.of("status", "APPLIED", "eventId", req.eventId());
    }

    @GetMapping("/accounts/{accountId}/balance")
    public BalanceResponse balance(@PathVariable("accountId") String accountId) {
        return service.balance(accountId);
    }

    @GetMapping("/accounts/{accountId}")
    public AccountDetails details(@PathVariable("accountId") String accountId) {
        return service.details(accountId);
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("service", "account-service", "status", "UP", "database", "UP");
    }
}
