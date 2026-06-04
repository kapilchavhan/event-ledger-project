package com.example.gateway.controller;

import com.example.gateway.dto.*;
import com.example.gateway.service.EventService;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
public class EventController {
    private final EventService service;
    private final MeterRegistry meter;

    public EventController(EventService s, MeterRegistry m) {
        this.service = s;
        this.meter = m;
    }

    @PostMapping("/events")
    public ResponseEntity<EventResponse> submit(@Valid @RequestBody EventRequest req) {
        meter.counter("gateway.events.submitted", "endpoint", "POST /events").increment();
        var result = service.submit(req);
        return ResponseEntity.status(result.duplicate() ? HttpStatus.OK : HttpStatus.CREATED).body(result.response());
    }

    @GetMapping("/events/{id}")
    public EventResponse get(@PathVariable("id") String id) {
        meter.counter("gateway.events.get", "endpoint", "GET /events/{id}").increment();
        return service.get(id);
    }

    @GetMapping("/events")
    public List<EventResponse> list(@RequestParam("account") String account) {
        meter.counter("gateway.events.list", "endpoint", "GET /events").increment();
        return service.list(account);
    }

    @GetMapping("/accounts/{id}/balance")
    public BalanceResponse balance(@PathVariable("id") String id) {
        return service.balance(id);
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("service", "event-gateway", "status", "UP", "database", "UP");
    }
}
