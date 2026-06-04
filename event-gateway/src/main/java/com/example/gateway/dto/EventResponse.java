package com.example.gateway.dto;

import com.example.gateway.entity.EventRecord;

import java.math.BigDecimal;
import java.time.Instant;

public record EventResponse(String eventId, String accountId, String type, BigDecimal amount, String currency,
                            Instant eventTimestamp, String metadataJson, String status) {
    public static EventResponse from(EventRecord e) {
        return new EventResponse(e.eventId, e.accountId, e.type, e.amount, e.currency, e.eventTimestamp, e.metadataJson, e.status);
    }
}
