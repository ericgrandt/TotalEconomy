package com.ericgrandt.totaleconomy.data.entity;

import java.math.BigDecimal;
import java.time.Instant;

public record LedgerEntity(
    long id,
    String transactionId,
    String type,
    String source,
    String reason,
    String playerId,
    String currencyCode,
    BigDecimal amount,
    BigDecimal balanceAfter,
    Instant createdAt
) {
}
