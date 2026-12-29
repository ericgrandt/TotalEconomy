package com.ericgrandt.totaleconomy.api.model;

import java.util.Objects;

/**
 * Identifies what caused a money change.
 *
 * <p>{@code source} uses the {@code plugin:subsystem} convention,
 * e.g. {@code totaleconomy:pay} or {@code totaleconomy-jobs:miner}.
 * {@code reason} is optional free text, e.g. {@code COAL_ORE}.
 */
public record TransactionContext(String source, String reason) {
    private static final int MAX_SOURCE_LENGTH = 64;
    private static final int MAX_REASON_LENGTH = 255;

    public TransactionContext {
        Objects.requireNonNull(source, "source must not be null");
        if (source.isBlank()) {
            throw new IllegalArgumentException("source must not be blank");
        }

        if (source.length() > MAX_SOURCE_LENGTH) {
            throw new IllegalArgumentException("source must not be longer than " + MAX_SOURCE_LENGTH + " characters");
        }

        if (reason != null && reason.length() > MAX_REASON_LENGTH) {
            throw new IllegalArgumentException("reason must not be longer than " + MAX_REASON_LENGTH + " characters");
        }
    }
}
