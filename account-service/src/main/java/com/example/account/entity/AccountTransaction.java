package com.example.account.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(indexes = @Index(name = "idx_acct_tx_ts", columnList = "accountId,eventTimestamp"))
public class AccountTransaction {
    @Id
    public String eventId;
    public String accountId;
    public String type;
    @Column(precision = 19, scale = 2)
    public BigDecimal amount;
    public String currency;
    public Instant eventTimestamp;

    protected AccountTransaction() {
    }

    public AccountTransaction(String eventId, String accountId, String type, BigDecimal amount, String currency, Instant eventTimestamp) {
        this.eventId = eventId;
        this.accountId = accountId;
        this.type = type;
        this.amount = amount;
        this.currency = currency;
        this.eventTimestamp = eventTimestamp;
    }
}
