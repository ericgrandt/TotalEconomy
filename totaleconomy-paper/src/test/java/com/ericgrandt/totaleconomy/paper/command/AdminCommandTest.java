package com.ericgrandt.totaleconomy.paper.command;

import com.ericgrandt.totaleconomy.common.data.TransactionUtil;
import com.ericgrandt.totaleconomy.common.testutils.TestTaskRunner;
import com.ericgrandt.totaleconomy.common.testutils.TestUtils;
import com.ericgrandt.totaleconomy.data.AccountData;
import com.ericgrandt.totaleconomy.data.CurrencyData;
import com.ericgrandt.totaleconomy.data.DatabaseBootstrapper;
import com.ericgrandt.totaleconomy.paper.mapper.CommandExceptionMapper;
import com.ericgrandt.totaleconomy.service.CacheService;
import com.ericgrandt.totaleconomy.service.TEEconomyService;
import com.ericgrandt.totaleconomy.testutils.TestSeeder;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.Logger;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class AdminCommandTest {
    @Mock
    private Logger loggerMock;

    @Mock
    private Player playerMock;

    @Mock
    private Player targetPlayerMock;

    @Mock
    private PlayerSelectorArgumentResolver resolverMock;

    private final TestTaskRunner taskRunner = new TestTaskRunner();
    private final CurrencyData currencyData = new CurrencyData();
    private final AccountData accountData = new AccountData();

    @Test
    @Tag("Integration")
    @SuppressWarnings("unchecked")
    public void executeBalance_WithCurrencyCodeArgument_ShouldReturnBalanceForCurrency() throws SQLException, CommandSyntaxException {
        // Arrange
        var dataSource = TestUtils.startTestDb(true, DatabaseBootstrapper::initSchema);
        TestSeeder.seedDefaultCurrency(dataSource);
        var coinCurrency = TestSeeder.seedCurrency(dataSource);
        var targetAccount = TestSeeder.seedAccount(dataSource, coinCurrency.code());

        when(targetPlayerMock.getUniqueId()).thenReturn(UUID.fromString(targetAccount.playerId()));
        when(targetPlayerMock.getName()).thenReturn("Test User");

        var transactionUtil = new TransactionUtil(dataSource);
        var exceptionMapper = new CommandExceptionMapper(loggerMock);
        var cacheService = new CacheService(transactionUtil, currencyData);
        var economyService = new TEEconomyService(transactionUtil, cacheService, currencyData, accountData);

        var ctx = mock(CommandContext.class);
        var source = mock(CommandSourceStack.class);
        when(ctx.getSource()).thenReturn(source);
        when(ctx.getArgument("player", PlayerSelectorArgumentResolver.class)).thenReturn(resolverMock);
        when(resolverMock.resolve(any())).thenReturn(List.of(targetPlayerMock));
        when(ctx.getArgument("currency", String.class)).thenReturn("COIN");
        when(source.getSender()).thenReturn(playerMock);

        var sut = new AdminCommand(taskRunner, exceptionMapper, economyService);

        // Act
        var actual = sut.executeBalance(ctx);
        var expected = Command.SINGLE_SUCCESS;

        // Assert
        assertEquals(expected, actual);
        verify(playerMock).sendMessage(Messages.adminBalance("Test User", "COIN", Component.text("10 Coins")));
    }

    @Test
    @Tag("Integration")
    @SuppressWarnings("unchecked")
    public void executeBalance_WithNoCurrencyCodeArgument_ShouldReturnBalanceForDefaultCurrency() throws SQLException, CommandSyntaxException {
        // Arrange
        var dataSource = TestUtils.startTestDb(true, DatabaseBootstrapper::initSchema);
        TestSeeder.seedDefaultCurrency(dataSource);
        var targetAccount = TestSeeder.seedAccount(dataSource, null);

        when(targetPlayerMock.getUniqueId()).thenReturn(UUID.fromString(targetAccount.playerId()));
        when(targetPlayerMock.getName()).thenReturn("Test User");

        var transactionUtil = new TransactionUtil(dataSource);
        var exceptionMapper = new CommandExceptionMapper(loggerMock);
        var cacheService = new CacheService(transactionUtil, currencyData);
        var economyService = new TEEconomyService(transactionUtil, cacheService, currencyData, accountData);

        var ctx = mock(CommandContext.class);
        var source = mock(CommandSourceStack.class);
        when(ctx.getSource()).thenReturn(source);
        when(ctx.getArgument("player", PlayerSelectorArgumentResolver.class)).thenReturn(resolverMock);
        when(resolverMock.resolve(any())).thenReturn(List.of(targetPlayerMock));
        when(source.getSender()).thenReturn(playerMock);

        var sut = new AdminCommand(taskRunner, exceptionMapper, economyService);

        // Act
        var actual = sut.executeBalance(ctx);
        var expected = Command.SINGLE_SUCCESS;

        // Assert
        assertEquals(expected, actual);
        verify(playerMock).sendMessage(Messages.adminBalance("Test User", "USD", Component.text("$10.00")));
    }

    @Test
    @Tag("Integration")
    @SuppressWarnings("unchecked")
    public void executeSet_WithCurrencyCodeArgument_ShouldReturnConfirmationMessage() throws SQLException, CommandSyntaxException {
        // Arrange
        var dataSource = TestUtils.startTestDb(true, DatabaseBootstrapper::initSchema);
        TestSeeder.seedDefaultCurrency(dataSource);
        var coinCurrency = TestSeeder.seedCurrency(dataSource);
        var targetAccount = TestSeeder.seedAccount(dataSource, coinCurrency.code());

        when(targetPlayerMock.getUniqueId()).thenReturn(UUID.fromString(targetAccount.playerId()));
        when(targetPlayerMock.getName()).thenReturn("Test User");

        var transactionUtil = new TransactionUtil(dataSource);
        var exceptionMapper = new CommandExceptionMapper(loggerMock);
        var cacheService = new CacheService(transactionUtil, currencyData);
        var economyService = new TEEconomyService(transactionUtil, cacheService, currencyData, accountData);

        var ctx = mock(CommandContext.class);
        var source = mock(CommandSourceStack.class);
        when(ctx.getSource()).thenReturn(source);
        when(ctx.getArgument("player", PlayerSelectorArgumentResolver.class)).thenReturn(resolverMock);
        when(resolverMock.resolve(any())).thenReturn(List.of(targetPlayerMock));
        when(ctx.getArgument("currency", String.class)).thenReturn("COIN");
        when(ctx.getArgument("amount", Double.class)).thenReturn(1d);
        when(source.getSender()).thenReturn(playerMock);

        var sut = new AdminCommand(taskRunner, exceptionMapper, economyService);

        // Act
        var actual = sut.executeSet(ctx);
        var expected = Command.SINGLE_SUCCESS;

        // Assert
        assertEquals(expected, actual);
        verify(playerMock).sendMessage(Messages.adminSet("Test User", "COIN", Component.text("1 Coin")));
    }

    @Test
    @Tag("Integration")
    @SuppressWarnings("unchecked")
    public void executeSet_WithNoCurrencyCodeArgument_ShouldReturnBalanceForDefaultCurrency() throws SQLException, CommandSyntaxException {
        // Arrange
        var dataSource = TestUtils.startTestDb(true, DatabaseBootstrapper::initSchema);
        TestSeeder.seedDefaultCurrency(dataSource);
        var targetAccount = TestSeeder.seedAccount(dataSource, null);

        when(targetPlayerMock.getUniqueId()).thenReturn(UUID.fromString(targetAccount.playerId()));
        when(targetPlayerMock.getName()).thenReturn("Test User");

        var transactionUtil = new TransactionUtil(dataSource);
        var exceptionMapper = new CommandExceptionMapper(loggerMock);
        var cacheService = new CacheService(transactionUtil, currencyData);
        var economyService = new TEEconomyService(transactionUtil, cacheService, currencyData, accountData);

        var ctx = mock(CommandContext.class);
        var source = mock(CommandSourceStack.class);
        when(ctx.getSource()).thenReturn(source);
        when(ctx.getArgument("player", PlayerSelectorArgumentResolver.class)).thenReturn(resolverMock);
        when(resolverMock.resolve(any())).thenReturn(List.of(targetPlayerMock));
        when(ctx.getArgument("amount", Double.class)).thenReturn(1d);
        when(source.getSender()).thenReturn(playerMock);

        var sut = new AdminCommand(taskRunner, exceptionMapper, economyService);

        // Act
        var actual = sut.executeSet(ctx);
        var expected = Command.SINGLE_SUCCESS;

        // Assert
        assertEquals(expected, actual);
        verify(playerMock).sendMessage(Messages.adminSet("Test User", "USD", Component.text("$1.00")));
    }

    @Test
    @Tag("Integration")
    @SuppressWarnings("unchecked")
    public void executeGive_WithCurrencyCodeArgument_ShouldReturnConfirmationMessage() throws SQLException, CommandSyntaxException {
        // Arrange
        var dataSource = TestUtils.startTestDb(true, DatabaseBootstrapper::initSchema);
        TestSeeder.seedDefaultCurrency(dataSource);
        var coinCurrency = TestSeeder.seedCurrency(dataSource);
        var targetAccount = TestSeeder.seedAccount(dataSource, coinCurrency.code());

        when(targetPlayerMock.getUniqueId()).thenReturn(UUID.fromString(targetAccount.playerId()));
        when(targetPlayerMock.getName()).thenReturn("Test User");

        var transactionUtil = new TransactionUtil(dataSource);
        var exceptionMapper = new CommandExceptionMapper(loggerMock);
        var cacheService = new CacheService(transactionUtil, currencyData);
        var economyService = new TEEconomyService(transactionUtil, cacheService, currencyData, accountData);

        var ctx = mock(CommandContext.class);
        var source = mock(CommandSourceStack.class);
        when(ctx.getSource()).thenReturn(source);
        when(ctx.getArgument("player", PlayerSelectorArgumentResolver.class)).thenReturn(resolverMock);
        when(resolverMock.resolve(any())).thenReturn(List.of(targetPlayerMock));
        when(ctx.getArgument("currency", String.class)).thenReturn("COIN");
        when(ctx.getArgument("amount", Double.class)).thenReturn(1d);
        when(source.getSender()).thenReturn(playerMock);

        var sut = new AdminCommand(taskRunner, exceptionMapper, economyService);

        // Act
        var actual = sut.executeGive(ctx);
        var expected = Command.SINGLE_SUCCESS;

        // Assert
        assertEquals(expected, actual);
        verify(playerMock).sendMessage(Messages.adminGive("Test User", Component.text("1 Coin")));
    }

    @Test
    @Tag("Integration")
    @SuppressWarnings("unchecked")
    public void executeGive_WithNoCurrencyCodeArgument_ShouldReturnBalanceForDefaultCurrency() throws SQLException, CommandSyntaxException {
        // Arrange
        var dataSource = TestUtils.startTestDb(true, DatabaseBootstrapper::initSchema);
        TestSeeder.seedDefaultCurrency(dataSource);
        var targetAccount = TestSeeder.seedAccount(dataSource, null);

        when(targetPlayerMock.getUniqueId()).thenReturn(UUID.fromString(targetAccount.playerId()));
        when(targetPlayerMock.getName()).thenReturn("Test User");

        var transactionUtil = new TransactionUtil(dataSource);
        var exceptionMapper = new CommandExceptionMapper(loggerMock);
        var cacheService = new CacheService(transactionUtil, currencyData);
        var economyService = new TEEconomyService(transactionUtil, cacheService, currencyData, accountData);

        var ctx = mock(CommandContext.class);
        var source = mock(CommandSourceStack.class);
        when(ctx.getSource()).thenReturn(source);
        when(ctx.getArgument("player", PlayerSelectorArgumentResolver.class)).thenReturn(resolverMock);
        when(resolverMock.resolve(any())).thenReturn(List.of(targetPlayerMock));
        when(ctx.getArgument("amount", Double.class)).thenReturn(1d);
        when(source.getSender()).thenReturn(playerMock);

        var sut = new AdminCommand(taskRunner, exceptionMapper, economyService);

        // Act
        var actual = sut.executeGive(ctx);
        var expected = Command.SINGLE_SUCCESS;

        // Assert
        assertEquals(expected, actual);
        verify(playerMock).sendMessage(Messages.adminGive("Test User", Component.text("$1.00")));
    }

    @Test
    @Tag("Integration")
    @SuppressWarnings("unchecked")
    public void executeTake_WithCurrencyCodeArgument_ShouldReturnConfirmationMessage() throws SQLException, CommandSyntaxException {
        // Arrange
        var dataSource = TestUtils.startTestDb(true, DatabaseBootstrapper::initSchema);
        TestSeeder.seedDefaultCurrency(dataSource);
        var coinCurrency = TestSeeder.seedCurrency(dataSource);
        var targetAccount = TestSeeder.seedAccount(dataSource, coinCurrency.code());

        when(targetPlayerMock.getUniqueId()).thenReturn(UUID.fromString(targetAccount.playerId()));
        when(targetPlayerMock.getName()).thenReturn("Test User");

        var transactionUtil = new TransactionUtil(dataSource);
        var exceptionMapper = new CommandExceptionMapper(loggerMock);
        var cacheService = new CacheService(transactionUtil, currencyData);
        var economyService = new TEEconomyService(transactionUtil, cacheService, currencyData, accountData);

        var ctx = mock(CommandContext.class);
        var source = mock(CommandSourceStack.class);
        when(ctx.getSource()).thenReturn(source);
        when(ctx.getArgument("player", PlayerSelectorArgumentResolver.class)).thenReturn(resolverMock);
        when(resolverMock.resolve(any())).thenReturn(List.of(targetPlayerMock));
        when(ctx.getArgument("currency", String.class)).thenReturn("COIN");
        when(ctx.getArgument("amount", Double.class)).thenReturn(1d);
        when(source.getSender()).thenReturn(playerMock);

        var sut = new AdminCommand(taskRunner, exceptionMapper, economyService);

        // Act
        var actual = sut.executeTake(ctx);
        var expected = Command.SINGLE_SUCCESS;

        // Assert
        assertEquals(expected, actual);
        verify(playerMock).sendMessage(Messages.adminTake("Test User", Component.text("1 Coin")));
    }

    @Test
    @Tag("Integration")
    @SuppressWarnings("unchecked")
    public void executeTake_WithNoCurrencyCodeArgument_ShouldReturnBalanceForDefaultCurrency() throws SQLException, CommandSyntaxException {
        // Arrange
        var dataSource = TestUtils.startTestDb(true, DatabaseBootstrapper::initSchema);
        TestSeeder.seedDefaultCurrency(dataSource);
        var targetAccount = TestSeeder.seedAccount(dataSource, null);

        when(targetPlayerMock.getUniqueId()).thenReturn(UUID.fromString(targetAccount.playerId()));
        when(targetPlayerMock.getName()).thenReturn("Test User");

        var transactionUtil = new TransactionUtil(dataSource);
        var exceptionMapper = new CommandExceptionMapper(loggerMock);
        var cacheService = new CacheService(transactionUtil, currencyData);
        var economyService = new TEEconomyService(transactionUtil, cacheService, currencyData, accountData);

        var ctx = mock(CommandContext.class);
        var source = mock(CommandSourceStack.class);
        when(ctx.getSource()).thenReturn(source);
        when(ctx.getArgument("player", PlayerSelectorArgumentResolver.class)).thenReturn(resolverMock);
        when(resolverMock.resolve(any())).thenReturn(List.of(targetPlayerMock));
        when(ctx.getArgument("amount", Double.class)).thenReturn(1d);
        when(source.getSender()).thenReturn(playerMock);

        var sut = new AdminCommand(taskRunner, exceptionMapper, economyService);

        // Act
        var actual = sut.executeTake(ctx);
        var expected = Command.SINGLE_SUCCESS;

        // Assert
        assertEquals(expected, actual);
        verify(playerMock).sendMessage(Messages.adminTake("Test User", Component.text("$1.00")));
    }
}
