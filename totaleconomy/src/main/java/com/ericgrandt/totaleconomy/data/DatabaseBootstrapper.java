package com.ericgrandt.totaleconomy.data;

import com.ericgrandt.totaleconomy.config.TEConfig;

import java.sql.Connection;
import java.sql.SQLException;

// TODO: Look into creating a DB dialect interface that supports other DBs besides MySQL
public class DatabaseBootstrapper {
    public static void initSchema(Connection conn) throws SQLException {
        createCurrencyTable(conn);
        createAccountTable(conn);
        createLedgerTable(conn);
    }

    public static void initData(Connection conn, TEConfig config) throws SQLException {
        seedDefaultCurrency(conn, config);
    }

    private static void createCurrencyTable(Connection conn) throws SQLException {
        var sql = """
            CREATE TABLE IF NOT EXISTS te_currency (
                id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                code VARCHAR(10) NOT NULL UNIQUE,
                name VARCHAR(20) NOT NULL UNIQUE,
                plural_name VARCHAR(21) NOT NULL UNIQUE,
                symbol VARCHAR(4),
                fractional_digits INT NOT NULL,
                starting_balance DECIMAL(19, 4) NOT NULL DEFAULT 0,
                is_default BOOLEAN NOT NULL,
                created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
            """;

        try (var stmt = conn.createStatement()) {
            stmt.execute(sql);
        }
    }

    private static void createAccountTable(Connection conn) throws SQLException {
        var sql = """
            CREATE TABLE IF NOT EXISTS te_account (
                id INT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                player_id VARCHAR(36) NOT NULL,
                currency_code VARCHAR(10) NOT NULL,
                balance DECIMAL(19, 4) NOT NULL DEFAULT 0,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (currency_code) REFERENCES te_currency(code) ON DELETE CASCADE,
                UNIQUE KEY uk_te_account_player_currency (player_id, currency_code)
            )
            """;

        try (var stmt = conn.createStatement()) {
            stmt.execute(sql);
        }
    }

    private static void createLedgerTable(Connection conn) throws SQLException {
        var sql = """
            CREATE TABLE IF NOT EXISTS te_ledger (
                id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                transaction_id VARCHAR(36) NOT NULL,
                type VARCHAR(16) NOT NULL,
                source VARCHAR(64) NOT NULL,
                reason VARCHAR(255),
                player_id VARCHAR(36) NOT NULL,
                currency_code VARCHAR(10) NOT NULL,
                amount DECIMAL(19, 4) NOT NULL,
                balance_after DECIMAL(19, 4) NOT NULL,
                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (currency_code) REFERENCES te_currency(code),
                INDEX idx_ledger_player_currency_id (player_id, currency_code, id),
                INDEX idx_ledger_transaction_id (transaction_id),
                INDEX idx_ledger_created_at (created_at)
            )
            """;

        try (var stmt = conn.createStatement()) {
            stmt.execute(sql);
        }
    }

    private static void seedDefaultCurrency(Connection conn, TEConfig config) throws SQLException {
        String sql = """
            INSERT IGNORE INTO te_currency (
                code,
                name,
                plural_name,
                symbol,
                fractional_digits,
                starting_balance,
                is_default
            ) VALUES (
                ?,
                ?,
                ?,
                ?,
                ?,
                ?,
                true
            )
            """;

        try (var stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, config.defaultCurrency().code());
            stmt.setString(2, config.defaultCurrency().name());
            stmt.setString(3, config.defaultCurrency().pluralName());
            stmt.setString(4, config.defaultCurrency().symbol());
            stmt.setInt(5, config.defaultCurrency().fractionalDigits());
            stmt.setBigDecimal(6, config.defaultCurrency().startingBalance());
            stmt.execute();
        }
    }
}
