package com.ericgrandt.totaleconomy.config;

public record TEConfig(DatabaseConfig database, DefaultCurrencyConfig defaultCurrency, LedgerConfig ledger) {
}
