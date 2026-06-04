package com.example.account;

import com.example.account.dto.TransactionRequest;
import com.example.account.repo.TransactionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AccountServiceApplicationTests {
    @Autowired
    MockMvc mvc;
    @Autowired
    ObjectMapper mapper;
    @Autowired
    TransactionRepository repo;

    @Test
    void balanceIsIdempotentAndCorrect() throws Exception {
        var t1 = new TransactionRequest("evt-1", "CREDIT", new BigDecimal("100.00"), "USD", Instant.parse("2026-05-15T10:00:00Z"));
        var t2 = new TransactionRequest("evt-2", "DEBIT", new BigDecimal("40.00"), "USD", Instant.parse("2026-05-15T09:00:00Z"));
        mvc.perform(post("/accounts/acct-1/transactions").header("X-Trace-Id", "trace-test").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(t1))).andExpect(status().isOk()).andExpect(header().string("X-Trace-Id", "trace-test"));
        mvc.perform(post("/accounts/acct-1/transactions").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(t1))).andExpect(status().isOk());
        mvc.perform(post("/accounts/acct-1/transactions").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(t2))).andExpect(status().isOk());
        mvc.perform(get("/accounts/acct-1/balance")).andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(60.00));
        assertThat(repo.count()).isEqualTo(2);
    }
}
