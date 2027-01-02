package com.ericgrandt.totaleconomy.service;

import com.ericgrandt.totaleconomy.api.dto.DepositResult;
import com.ericgrandt.totaleconomy.api.dto.GetAccountBalanceResult;
import com.ericgrandt.totaleconomy.api.dto.SetBalanceResult;
import com.ericgrandt.totaleconomy.api.dto.TransferResult;
import com.ericgrandt.totaleconomy.api.dto.WithdrawResult;
import com.ericgrandt.totaleconomy.api.exception.AccountNotFoundException;
import com.ericgrandt.totaleconomy.api.exception.CurrencyNotFoundException;
import com.ericgrandt.totaleconomy.api.exception.DatabaseException;
import com.ericgrandt.totaleconomy.api.exception.InsufficientFundsException;
import com.ericgrandt.totaleconomy.api.exception.SelfTransferException;
import com.ericgrandt.totaleconomy.api.service.EconomyService;
import com.ericgrandt.totaleconomy.common.data.TransactionUtil;
import com.ericgrandt.totaleconomy.data.AccountData;
import com.ericgrandt.totaleconomy.data.CurrencyData;
import com.ericgrandt.totaleconomy.dto.CreateAccountDto;
import com.ericgrandt.totaleconomy.model.TEAccount;
import com.ericgrandt.totaleconomy.model.TECurrency;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;

// TODO: For withdraw, deposit, transfer, and setBalance we'll need to round the amount using the
//  currency.fractionalDigits. Otherwise we end up with some unintended rounding issues.
public class TEEconomyService implements EconomyService<TECurrency> {
    private final TransactionUtil transactionUtil;
    private final CacheService cacheService;
    private final CurrencyData currencyData;
    private final AccountData accountData;

    public TEEconomyService(
        TransactionUtil transactionUtil,
        CacheService cacheService,
        CurrencyData currencyData,
        AccountData accountData
    ) {
        this.transactionUtil = transactionUtil;
        this.cacheService = cacheService;
        this.currencyData = currencyData;
        this.accountData = accountData;
    }

    @Override
    public TECurrency getDefaultCurrency() {
        return cacheService.getDefaultCurrency();
    }

    @Override
    public Map<String, TECurrency> getSupportedCurrencies() {
        return cacheService.getCurrencies();
    }

    @Override
    public TEAccount createAccount(UUID playerId, String currencyCode) {
        try {
            return transactionUtil.runInTransaction(conn -> {
                var currency = currencyData.getCurrency(conn, currencyCode)
                    .orElseThrow(CurrencyNotFoundException::new);

                return accountData.createAccount(
                    conn,
                    new CreateAccountDto(playerId, currencyCode, currency.startingBalance())
                );
            });
        } catch (SQLException e) {
            throw new DatabaseException("database exception while creating account", e);
        }
    }

    @Override
    public GetAccountBalanceResult getAccountBalance(UUID playerId, String currencyCode) {
        try {
            return transactionUtil.runInTransaction(conn -> {
                var currency = currencyData.getCurrency(conn, currencyCode).orElseThrow(CurrencyNotFoundException::new);
                var account = accountData.getAccount(conn, playerId, currency.code()).orElseThrow(
                    AccountNotFoundException::new
                );

                return new GetAccountBalanceResult(currency, account.balance());
            });
        } catch (SQLException e) {
            throw new DatabaseException("database exception while getting an account balance", e);
        }
    }

    @Override
    public GetAccountBalanceResult getAccountBalance(UUID playerId) {
        try {
            var currency = transactionUtil.runInTransaction(currencyData::getDefaultCurrency);
            return getAccountBalance(playerId, currency.code());
        } catch (SQLException e) {
            throw new DatabaseException("database exception while getting an account balance", e);
        }
    }

    @Override
    public WithdrawResult withdraw(UUID playerId, String currencyCode, BigDecimal amount) {
        try {
            return transactionUtil.runInTransaction(conn -> {
                var currency = currencyData.getCurrency(conn, currencyCode).orElseThrow(CurrencyNotFoundException::new);

                var account = accountData.getAccount(conn, playerId, currency.code())
                    .orElseThrow(AccountNotFoundException::new);
                var balanceAfterOpt = accountData.withdraw(conn, playerId, currency.code(), amount, true);
                if (balanceAfterOpt.isEmpty()) {
                    // TODO: There is a small chance withdraw will fail for a different reason than
                    //  insufficient funds
                    throw new InsufficientFundsException();
                }

                return new WithdrawResult(currency, amount, account.balance().subtract(amount));
            });
        } catch (SQLException e) {
            throw new DatabaseException("database exception while withdrawing from account", e);
        }
    }

    @Override
    public WithdrawResult withdraw(UUID playerId, BigDecimal amount) {
        try {
            var currency = transactionUtil.runInTransaction(currencyData::getDefaultCurrency);
            return withdraw(playerId, currency.code(), amount);
        } catch (SQLException e) {
            throw new DatabaseException("database exception while withdrawing from account", e);
        }
    }

    @Override
    public DepositResult deposit(UUID playerId, String currencyCode, BigDecimal amount) {
        try {
            return transactionUtil.runInTransaction(conn -> {
                var currency = currencyData.getCurrency(conn, currencyCode).orElseThrow(CurrencyNotFoundException::new);

                var account = accountData.getAccount(conn, playerId, currency.code())
                    .orElseThrow(AccountNotFoundException::new);
                var balanceAfterOpt = accountData.deposit(conn, playerId, currency.code(), amount);
                if (balanceAfterOpt.isEmpty()) {
                    return new DepositResult(currency, BigDecimal.ZERO, account.balance());
                }

                return new DepositResult(currency, amount, account.balance().add(amount));
            });
        } catch (SQLException e) {
            throw new DatabaseException("database exception while depositing into account", e);
        }
    }

    @Override
    public DepositResult deposit(UUID playerId, BigDecimal amount) {
        try {
            var currency = transactionUtil.runInTransaction(currencyData::getDefaultCurrency);
            return deposit(playerId, currency.code(), amount);
        } catch (SQLException e) {
            throw new DatabaseException("database exception while depositing into account", e);
        }
    }

    @Override
    public TransferResult transfer(UUID fromPlayerId, UUID toPlayerId, String currencyCode, BigDecimal amount) {
        if (fromPlayerId.equals(toPlayerId)) {
            throw new SelfTransferException();
        }

        try {
            return transactionUtil.runInTransaction(conn -> {
                var currency = currencyData.getCurrency(conn, currencyCode).orElseThrow(CurrencyNotFoundException::new);

                accountData.getAccount(conn, fromPlayerId, currency.code()).orElseThrow(AccountNotFoundException::new);
                accountData.getAccount(conn, toPlayerId, currency.code()).orElseThrow(AccountNotFoundException::new);

                var balanceAfterOpt = accountData.withdraw(conn, fromPlayerId, currency.code(), amount, true);
                if (balanceAfterOpt.isEmpty()) {
                    throw new InsufficientFundsException();
                }

                accountData.deposit(conn, toPlayerId, currency.code(), amount);

                return new TransferResult(currency, amount);
            });
        } catch (SQLException e) {
            throw new DatabaseException("database exception while performing transfer", e);
        }
    }

    @Override
    public TransferResult transfer(UUID fromPlayerId, UUID toPlayerId, BigDecimal amount) {
        try {
            var currency = transactionUtil.runInTransaction(currencyData::getDefaultCurrency);
            return transfer(fromPlayerId, toPlayerId, currency.code(), amount);
        } catch (SQLException e) {
            throw new DatabaseException("database exception while performing transfer", e);
        }
    }

    @Override
    public SetBalanceResult setBalance(UUID playerId, String currencyCode, BigDecimal amount) {
        try {
            return transactionUtil.runInTransaction(conn -> {
                var currency = currencyData.getCurrency(conn, currencyCode).orElseThrow(CurrencyNotFoundException::new);

                var account = accountData.getAccount(conn, playerId, currency.code())
                    .orElseThrow(AccountNotFoundException::new);
                var success = accountData.setBalance(conn, playerId, currency.code(), amount);
                if (!success) {
                    return new SetBalanceResult(currency, account.balance());
                }

                return new SetBalanceResult(currency, amount);
            });
        } catch (SQLException e) {
            throw new DatabaseException("database exception while setting account balance", e);
        }
    }

    @Override
    public SetBalanceResult setBalance(UUID playerId, BigDecimal amount) {
        try {
            var currency = transactionUtil.runInTransaction(currencyData::getDefaultCurrency);
            return setBalance(playerId, currency.code(), amount);
        } catch (SQLException e) {
            throw new DatabaseException("database exception while setting account balance", e);
        }
    }
}
