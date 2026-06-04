package com.example.account.dto;

import java.math.BigDecimal;
import java.util.List;

public record AccountDetails(String accountId, BigDecimal balance, List<?> recentTransactions) {
}
