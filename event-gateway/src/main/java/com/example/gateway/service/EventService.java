package com.example.gateway.service;

import com.example.gateway.client.AccountClient;
import com.example.gateway.dto.*;
import com.example.gateway.entity.EventRecord;
import com.example.gateway.repo.EventRecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class EventService {
    private final EventRecordRepository repo;
    private final AccountClient accountClient;
    private final ObjectMapper mapper;

    public EventService(EventRecordRepository repo, AccountClient accountClient, ObjectMapper mapper) {
        this.repo = repo;
        this.accountClient = accountClient;
        this.mapper = mapper;
    }

    @Transactional
    public SubmitResult submit(EventRequest r) {
        Optional<EventRecord> existing = repo.findById(r.eventId());
        if (existing.isPresent()) return new SubmitResult(EventResponse.from(existing.get()), true);
        try {
            String metadata = mapper.writeValueAsString(r.metadata() == null ? Map.of() : r.metadata());
            EventRecord e = new EventRecord(r.eventId(), r.accountId(), r.type(), r.amount(), r.currency(), r.eventTimestamp(), metadata, "RECEIVED");
            repo.saveAndFlush(e);
            accountClient.apply(r.accountId(), new TransactionRequest(r.eventId(), r.type(), r.amount(), r.currency(), r.eventTimestamp()));
            e.status = "APPLIED";
            return new SubmitResult(EventResponse.from(repo.save(e)), false);
        } catch (DataIntegrityViolationException ex) {
            EventRecord e = repo.findById(r.eventId()).orElseThrow();
            return new SubmitResult(EventResponse.from(e), true);
        } catch (AccountClient.AccountServiceUnavailableException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Account Service unavailable: " + ex.getMessage());
        } catch (Exception ex) {
            if (ex instanceof ResponseStatusException rs) throw rs;
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Account Service unavailable or timed out");
        }
    }

    public EventResponse get(String id) {
        return repo.findById(id).map(EventResponse::from).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "event not found"));
    }

    public List<EventResponse> list(String acct) {
        return repo.findByAccountIdOrderByEventTimestampAsc(acct).stream().map(EventResponse::from).toList();
    }

    public BalanceResponse balance(String acct) {
        try {
            return accountClient.balance(acct);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Account Service unreachable");
        }
    }

    public record SubmitResult(EventResponse response, boolean duplicate) {
    }
}
