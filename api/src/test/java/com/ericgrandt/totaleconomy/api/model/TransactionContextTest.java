package com.ericgrandt.totaleconomy.api.model;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class TransactionContextTest {
    @Test
    @Tag("Unit")
    public void constructor_WithValidSourceAndReason_ShouldNotThrow() {
        // Arrange/Act/Assert
        new TransactionContext("a".repeat(64), "a".repeat(255));
    }

    @Test
    @Tag("Unit")
    public void constructor_WithValidSourceAndNullReason_ShouldNotThrow() {
        // Arrange/Act/Assert
        new TransactionContext("source", null);
    }

    @Test
    @Tag("Unit")
    public void constructor_WithNullSource_ShouldThrowNullPointerException() {
        // Arrange/Act/Assert
        assertThrows(NullPointerException.class, () -> new TransactionContext(null, "reason"));
    }

    @Test
    @Tag("Unit")
    public void constructor_WithEmptySource_ShouldThrowIllegalArgumentException() {
        // Arrange/Act/Assert
        var actual = assertThrows(IllegalArgumentException.class, () -> new TransactionContext("", "reason"));

        assertEquals("source must not be blank", actual.getMessage());
    }

    @Test
    @Tag("Unit")
    public void constructor_WithWhitespaceSource_ShouldThrowIllegalArgumentException() {
        // Arrange/Act/Assert
        var actual = assertThrows(IllegalArgumentException.class, () -> new TransactionContext("   ", "reason"));

        assertEquals("source must not be blank", actual.getMessage());
    }

    @Test
    @Tag("Unit")
    public void constructor_WithSourceLengthOverMax_ShouldThrowIllegalArgumentException() {
        // Arrange/Act/Assert
        var actual = assertThrows(IllegalArgumentException.class, () -> new TransactionContext("a".repeat(65), "reason"));

        assertEquals("source must not be longer than 64 characters", actual.getMessage());
    }

    @Test
    @Tag("Unit")
    public void constructor_WithReasonLengthOverMax_ShouldThrowIllegalArgumentException() {
        // Arrange/Act/Assert
        var actual = assertThrows(IllegalArgumentException.class, () -> new TransactionContext("source", "a".repeat(256)));

        assertEquals("reason must not be longer than 255 characters", actual.getMessage());
    }
}
