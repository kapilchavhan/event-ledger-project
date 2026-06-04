package com.example.gateway.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(indexes = @Index(name = "idx_account_ts", columnList = "accountId,eventTimestamp"))
public class EventRecord {
    @Id
    public String eventId;
    public String accountId;
    public String type;
    @Column(precision = 19, scale = 2)
    public BigDecimal amount;
    public String currency;
    public Instant eventTimestamp;
    @Lob
    public String metadataJson;
    public String status;

    protected EventRecord() {
    }

    public EventRecord(String eventId, String accountId, String type, BigDecimal amount, String currency, Instant eventTimestamp, String metadataJson, String status) {
        this.eventId = eventId;
        this.accountId = accountId;
        this.type = type;
        this.amount = amount;
        this.currency = currency;
        this.eventTimestamp = eventTimestamp;
        this.metadataJson = metadataJson;
        this.status = status;
    }
}
