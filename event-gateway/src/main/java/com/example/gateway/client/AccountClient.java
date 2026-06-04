package com.example.gateway.client;

import com.example.gateway.dto.*;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.MDC;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;

@Component
public class AccountClient {
    private final WebClient webClient;

    public AccountClient(WebClient accountWebClient) {
        this.webClient = accountWebClient;
    }

    @CircuitBreaker(name = "accountService")
    @Retry(name = "accountService")
    public void apply(String accountId, TransactionRequest req) {
        String trace = MDC.get("traceId");
        webClient.post().uri("/accounts/{id}/transactions", accountId).header("X-Trace-Id", trace == null ? "" : trace).contentType(MediaType.APPLICATION_JSON).bodyValue(req).retrieve().onStatus(HttpStatusCode::isError, r -> r.bodyToMono(String.class).defaultIfEmpty("Account Service error").flatMap(b -> Mono.error(new AccountServiceUnavailableException(b)))).toBodilessEntity().timeout(Duration.ofSeconds(2)).block();
    }

    @CircuitBreaker(name = "accountService")
    public BalanceResponse balance(String accountId) {
        String trace = MDC.get("traceId");
        return webClient.get().uri("/accounts/{id}/balance", accountId).header("X-Trace-Id", trace == null ? "" : trace).retrieve().bodyToMono(BalanceResponse.class).timeout(Duration.ofSeconds(2)).block();
    }

    public static class AccountServiceUnavailableException extends RuntimeException {
        public AccountServiceUnavailableException(String m) {
            super(m);
        }
    }
}
