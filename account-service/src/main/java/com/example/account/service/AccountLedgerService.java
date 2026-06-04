package com.example.account.service;

import com.example.account.dto.*;
import com.example.account.entity.AccountTransaction;
import com.example.account.repo.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class AccountLedgerService {
    private final TransactionRepository repo;

    public AccountLedgerService(TransactionRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public void apply(String accountId, TransactionRequest r) {
        if (repo.existsById(r.eventId())) return;
        repo.save(new AccountTransaction(r.eventId(), accountId, r.type(), r.amount(), r.currency(), r.eventTimestamp()));
    }

    public BalanceResponse balance(String accountId) {
        BigDecimal b = repo.balance(accountId);
        return new BalanceResponse(accountId, b, "USD");
    }

    public AccountDetails details(String accountId) {
        return new AccountDetails(accountId, repo.balance(accountId), repo.findTop10ByAccountIdOrderByEventTimestampDesc(accountId));
    }
}
