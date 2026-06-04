package com.example.gateway;

import com.example.gateway.dto.EventRequest;
import com.example.gateway.repo.EventRecordRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class EventGatewayApplicationTests {

    static WireMockServer wm = new WireMockServer(0);

    static {
        wm.start();
    }

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("account-service.base-url", () -> "http://localhost:" + wm.port());
    }

    @AfterAll
    static void stop() {
        wm.stop();
    }

    @BeforeEach
    void setup() {
        wm.resetAll();
        repo.deleteAll();
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper mapper;

    @Autowired
    EventRecordRepository repo;

    EventRequest evt(String id, String type, String amount, String ts) {
        return new EventRequest(
                id,
                "acct-9",
                type,
                new BigDecimal(amount),
                "USD",
                Instant.parse(ts),
                Map.of("source", "test")
        );
    }

    @Test
    void idempotencyOutOfOrderAndTracePropagation() throws Exception {
        wm.stubFor(com.github.tomakehurst.wiremock.client.WireMock
                .post(urlPathEqualTo("/accounts/acct-9/transactions"))
                .willReturn(okJson("{\"status\":\"APPLIED\"}")));

        mvc.perform(post("/events")
                        .header("X-Trace-Id", "trace-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(
                                evt("evt-b", "CREDIT", "50.00", "2026-05-15T12:00:00Z")
                        )))
                .andExpect(status().isCreated())
                .andExpect(header().string("X-Trace-Id", "trace-123"));

        mvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(
                                evt("evt-a", "DEBIT", "10.00", "2026-05-15T10:00:00Z")
                        )))
                .andExpect(status().isCreated());

        mvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(
                                evt("evt-a", "DEBIT", "10.00", "2026-05-15T10:00:00Z")
                        )))
                .andExpect(status().isOk());

        mvc.perform(get("/events")
                        .param("account", "acct-9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].eventId").value("evt-a"))
                .andExpect(jsonPath("$[1].eventId").value("evt-b"));

        assertThat(repo.count()).isEqualTo(2);

        wm.verify(postRequestedFor(urlPathEqualTo("/accounts/acct-9/transactions"))
                .withHeader("X-Trace-Id", equalTo("trace-123")));
    }

    @Test
    void validationRejectsBadAmount() throws Exception {
        mvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(
                                evt("evt-bad", "CREDIT", "0", "2026-05-15T12:00:00Z")
                        )))
                .andExpect(status().isBadRequest());
    }

    @Test
    void accountFailureReturns503AndReadsStillWork() throws Exception {
        wm.stubFor(com.github.tomakehurst.wiremock.client.WireMock
                .post(urlPathEqualTo("/accounts/acct-9/transactions"))
                .willReturn(serverError()));

        mvc.perform(post("/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(
                                evt("evt-down", "CREDIT", "25.00", "2026-05-15T12:00:00Z")
                        )))
                .andExpect(status().isServiceUnavailable());

        mvc.perform(get("/events/evt-down"))
                .andExpect(status().isNotFound());
    }
}