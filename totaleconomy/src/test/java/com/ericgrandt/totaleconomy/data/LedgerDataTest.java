package com.ericgrandt.totaleconomy.data;

import com.ericgrandt.totaleconomy.api.model.TransactionContext;
import com.ericgrandt.totaleconomy.common.data.TransactionUtil;
import com.ericgrandt.totaleconomy.common.testutils.TestUtils;
import com.ericgrandt.totaleconomy.data.entity.LedgerEntity;
import com.ericgrandt.totaleconomy.dto.LedgerLogRequest;
import com.ericgrandt.totaleconomy.model.TransactionType;
import com.ericgrandt.totaleconomy.testutils.TestSeeder;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

public class LedgerDataTest {
    @Test
    @Tag("Integration")
    public void log_WithSuccess() throws SQLException {
        // Arrange
        var dataSource = TestUtils.startTestDb(true, DatabaseBootstrapper::initSchema);
        var currency = TestSeeder.seedDefaultCurrency(dataSource);
        var util = new TransactionUtil(dataSource);

        var fromPlayerId = UUID.randomUUID();
        var toPlayerId = UUID.randomUUID();
        var ctx = new TransactionContext("source", "reason");
        var reqs = List.of(
            new LedgerLogRequest(fromPlayerId, currency.code(), BigDecimal.valueOf(-1), BigDecimal.ZERO),
            new LedgerLogRequest(toPlayerId, currency.code(), BigDecimal.ONE, BigDecimal.TEN)
        );

        var sut = new LedgerData();

        // Act/Assert
        util.runInTransaction(conn -> {
            sut.log(conn, TransactionType.TRANSFER, ctx, reqs);

            var actual = getLedgerEntries(conn);
            var expected = List.of(
                new LedgerEntity(
                    1,
                    actual.getFirst().transactionId(),
                    "TRANSFER",
                    "source",
                    "reason",
                    fromPlayerId.toString(),
                    currency.code(),
                    BigDecimal.valueOf(-1).setScale(4, RoundingMode.DOWN),
                    BigDecimal.ZERO.setScale(4, RoundingMode.DOWN),
                    actual.getFirst().createdAt()
                ),
                new LedgerEntity(
                    2,
                    actual.getFirst().transactionId(),
                    "TRANSFER",
                    "source",
                    "reason",
                    toPlayerId.toString(),
                    currency.code(),
                    BigDecimal.ONE.setScale(4, RoundingMode.DOWN),
                    BigDecimal.TEN.setScale(4, RoundingMode.DOWN),
                    actual.get(1).createdAt()
                )
            );

            assertThat(actual).usingRecursiveComparison().isEqualTo(expected);

            return null;
        });
    }

    private List<LedgerEntity> getLedgerEntries(Connection conn) throws SQLException {
        var query = "SELECT * FROM te_ledger ORDER BY id";

        var ledgerEntities = new ArrayList<LedgerEntity>();
        try (var stmt = conn.prepareStatement(query)) {
            try (var rs = stmt.executeQuery()) {
                while (rs.next()) {
                    ledgerEntities.add(
                        new LedgerEntity(
                            rs.getLong("id"),
                            rs.getString("transaction_id"),
                            rs.getString("type"),
                            rs.getString("source"),
                            rs.getString("reason"),
                            rs.getString("player_id"),
                            rs.getString("currency_code"),
                            rs.getBigDecimal("amount"),
                            rs.getBigDecimal("balance_after"),
                            rs.getTimestamp("created_at").toInstant()
                        )
                    );
                }
            }
        }

        return ledgerEntities;
    }
}
