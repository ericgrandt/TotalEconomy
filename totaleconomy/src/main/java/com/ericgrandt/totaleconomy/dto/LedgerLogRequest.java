package com.ericgrandt.totaleconomy.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record LedgerLogRequest(
    UUID playerId,
    String currencyCode,
    BigDecimal amount,
    BigDecimal balanceAfter
) {
}
