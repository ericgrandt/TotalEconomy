package com.ericgrandt.totaleconomy.paper.command;

import com.ericgrandt.totaleconomy.api.infra.AsyncTaskRunner;
import com.ericgrandt.totaleconomy.api.service.EconomyService;
import com.ericgrandt.totaleconomy.model.TECurrency;
import com.ericgrandt.totaleconomy.paper.mapper.CommandExceptionMapper;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import org.bukkit.entity.Player;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class AdminCommand {
    private final AsyncTaskRunner taskRunner;
    private final CommandExceptionMapper exceptionMapper;
    private final EconomyService<TECurrency> economyService;

    public AdminCommand(
        AsyncTaskRunner taskRunner,
        CommandExceptionMapper exceptionMapper,
        EconomyService<TECurrency> economyService
    ) {
        this.taskRunner = taskRunner;
        this.exceptionMapper = exceptionMapper;
        this.economyService = economyService;
    }

    public LiteralCommandNode<CommandSourceStack> build() {
        var adminCommand = Commands.literal("teadmin");
        adminCommand.then(buildAdminBalanceCommand());
        adminCommand.then(buildAdminSetCommand());
        adminCommand.then(buildAdminGiveCommand());
        adminCommand.then(buildAdminTakeCommand());

        return adminCommand.build();
    }

    private LiteralArgumentBuilder<CommandSourceStack> buildAdminBalanceCommand() {
        return Commands.literal("balance").then(
            Commands.argument("player", ArgumentTypes.player()).then(
                Commands.argument("currency", StringArgumentType.string())
                    .suggests(this::listCurrencies)
                    .executes(this::executeBalance)
            ).executes(this::executeBalance)
        );
    }

    private LiteralArgumentBuilder<CommandSourceStack> buildAdminSetCommand() {
        return Commands.literal("set")
            .then(Commands.argument("player", ArgumentTypes.player())
                .then(
                    Commands.argument("amount", DoubleArgumentType.doubleArg())
                        .executes(this::executeSet)
                        .then(
                            Commands.argument("currency", StringArgumentType.string())
                                .suggests(this::listCurrencies)
                                .executes(this::executeSet)
                        )
                )
            );
    }

    private LiteralArgumentBuilder<CommandSourceStack> buildAdminGiveCommand() {
        return Commands.literal("give")
            .then(Commands.argument("player", ArgumentTypes.player())
                .then(
                    Commands.argument("amount", DoubleArgumentType.doubleArg())
                        .executes(this::executeGive)
                        .then(
                            Commands.argument("currency", StringArgumentType.string())
                                .suggests(this::listCurrencies)
                                .executes(this::executeGive)
                        )
                )
            );
    }

    private LiteralArgumentBuilder<CommandSourceStack> buildAdminTakeCommand() {
        return Commands.literal("take")
            .then(Commands.argument("player", ArgumentTypes.player())
                .then(
                    Commands.argument("amount", DoubleArgumentType.doubleArg())
                        .executes(this::executeTake)
                        .then(
                            Commands.argument("currency", StringArgumentType.string())
                                .suggests(this::listCurrencies)
                                .executes(this::executeTake)
                        )
                )
            );
    }

    int executeBalance(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        var player = (Player) ctx.getSource().getSender();
        var target = ctx.getArgument("player", PlayerSelectorArgumentResolver.class)
            .resolve(ctx.getSource())
            .getFirst();

        var currencyCodeOpt = getCurrencyArgValue(ctx);
        taskRunner.runAsync(() -> {
            try {
                var balanceResult = currencyCodeOpt.isPresent() ?
                    economyService.getAccountBalance(target.getUniqueId(), currencyCodeOpt.get()) :
                    economyService.getAccountBalance(target.getUniqueId());
                var formattedBalance = balanceResult.currency().format(balanceResult.balance());

                player.sendMessage(Messages.adminBalance(target.getName(), balanceResult.currency().code(), formattedBalance));
            } catch (Exception e) {
                player.sendMessage(exceptionMapper.handleException(e));
            }
        });

        return Command.SINGLE_SUCCESS;
    }

    int executeSet(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        var player = (Player) ctx.getSource().getSender();
        var target = ctx.getArgument("player", PlayerSelectorArgumentResolver.class)
            .resolve(ctx.getSource())
            .getFirst();
        var amount = BigDecimal.valueOf(ctx.getArgument("amount", Double.class));

        var currencyCodeOpt = getCurrencyArgValue(ctx);
        taskRunner.runAsync(() -> {
            try {
                var setBalanceResult = currencyCodeOpt.isPresent() ?
                    economyService.setBalance(target.getUniqueId(), currencyCodeOpt.get(), amount) :
                    economyService.setBalance(target.getUniqueId(), amount);
                var formattedBalance = setBalanceResult.currency().format(setBalanceResult.balance());

                player.sendMessage(Messages.adminSet(target.getName(), setBalanceResult.currency().code(), formattedBalance));
            } catch (Exception e) {
                player.sendMessage(exceptionMapper.handleException(e));
            }
        });

        return Command.SINGLE_SUCCESS;
    }

    int executeGive(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        var player = (Player) ctx.getSource().getSender();
        var target = ctx.getArgument("player", PlayerSelectorArgumentResolver.class)
            .resolve(ctx.getSource())
            .getFirst();
        var amount = BigDecimal.valueOf(ctx.getArgument("amount", Double.class));

        var currencyCodeOpt = getCurrencyArgValue(ctx);
        taskRunner.runAsync(() -> {
            try {
                var depositResult = currencyCodeOpt.isPresent() ?
                    economyService.deposit(target.getUniqueId(), currencyCodeOpt.get(), amount) :
                    economyService.deposit(target.getUniqueId(), amount);
                var formattedBalance = depositResult.currency().format(amount);

                player.sendMessage(Messages.adminGive(target.getName(), formattedBalance));
            } catch (Exception e) {
                player.sendMessage(exceptionMapper.handleException(e));
            }
        });

        return Command.SINGLE_SUCCESS;
    }

    int executeTake(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        var player = (Player) ctx.getSource().getSender();
        var target = ctx.getArgument("player", PlayerSelectorArgumentResolver.class)
            .resolve(ctx.getSource())
            .getFirst();
        var amount = BigDecimal.valueOf(ctx.getArgument("amount", Double.class));

        var currencyCodeOpt = getCurrencyArgValue(ctx);
        taskRunner.runAsync(() -> {
            try {
                var withdrawResult = currencyCodeOpt.isPresent() ?
                    economyService.withdraw(target.getUniqueId(), currencyCodeOpt.get(), amount) :
                    economyService.withdraw(target.getUniqueId(), amount);
                var formattedBalance = withdrawResult.currency().format(amount);

                player.sendMessage(Messages.adminTake(target.getName(), formattedBalance));
            } catch (Exception e) {
                player.sendMessage(exceptionMapper.handleException(e));
            }
        });

        return Command.SINGLE_SUCCESS;
    }


    private Optional<String> getCurrencyArgValue(CommandContext<CommandSourceStack> ctx) {
        try {
            return Optional.ofNullable(ctx.getArgument("currency", String.class));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    // TODO: Move to shared command function to dedupe
    private CompletableFuture<Suggestions> listCurrencies(
        CommandContext<CommandSourceStack> ctx,
        SuggestionsBuilder builder
    ) {
        for (var currencyCode : economyService.getSupportedCurrencies().keySet()) {
            builder.suggest(currencyCode);
        }

        return builder.buildFuture();
    }
}
