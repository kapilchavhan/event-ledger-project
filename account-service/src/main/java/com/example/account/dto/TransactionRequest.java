package com.example.account.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;

public record TransactionRequest(@NotBlank String eventId, @NotBlank @Pattern(regexp = "CREDIT|DEBIT") String type,
                                 @NotNull @DecimalMin(value = "0.0", inclusive = false) BigDecimal amount,
                                 @NotBlank String currency, @NotNull Instant eventTimestamp) {
}
