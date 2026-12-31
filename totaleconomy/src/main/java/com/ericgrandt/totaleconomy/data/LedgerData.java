package com.ericgrandt.totaleconomy.data;

import com.ericgrandt.totaleconomy.api.model.TransactionContext;
import com.ericgrandt.totaleconomy.dto.LedgerLogRequest;
import com.ericgrandt.totaleconomy.model.TransactionType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

public class LedgerData {
    public void log(Connection conn, TransactionType type, TransactionContext ctx, List<LedgerLogRequest> reqs) throws SQLException {
        var transactionId = UUID.randomUUID().toString();
        var insertQuery = """
            INSERT IGNORE INTO te_ledger(
                transaction_id,
                type,
                source,
                reason,
                player_id,
                currency_code,
                amount,
                balance_after
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;


        try (PreparedStatement stmt = conn.prepareStatement(insertQuery)) {
            for (var req : reqs) {
                stmt.setString(1, transactionId);
                stmt.setString(2, type.name());
                stmt.setString(3, ctx.source());
                stmt.setString(4, ctx.reason());
                stmt.setString(5, req.playerId().toString());
                stmt.setString(6, req.currencyCode());
                stmt.setBigDecimal(7, req.amount());
                stmt.setBigDecimal(8, req.balanceAfter());
                stmt.addBatch();
            }

             stmt.executeBatch();
        }
    }
}
