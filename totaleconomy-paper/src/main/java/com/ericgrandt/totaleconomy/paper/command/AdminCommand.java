package com.ericgrandt.totaleconomy.paper.command;

import com.ericgrandt.totaleconomy.api.infra.AsyncTaskRunner;
import com.ericgrandt.totaleconomy.api.service.EconomyService;
import com.ericgrandt.totaleconomy.model.TECurrency;
import com.ericgrandt.totaleconomy.paper.mapper.CommandExceptionMapper;
import com.mojang.brigadier.Command;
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
        adminCommand
            .then(buildAdminBalanceCommand());

        return adminCommand.build();
    }

    private LiteralArgumentBuilder<CommandSourceStack> buildAdminBalanceCommand() {
        // TODO: Add executes for when no currency is provided. Default to default currency.
        return Commands.literal("balance").then(
            Commands.argument("player", ArgumentTypes.player()).then(
                Commands.argument("currency", StringArgumentType.string())
                    .suggests(this::listCurrencies)
                    .executes(this::executeAdminBalance)
            )
        );
    }

    int executeAdminBalance(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        var player = (Player) ctx.getSource().getSender();
        var target = ctx.getArgument("player", PlayerSelectorArgumentResolver.class)
            .resolve(ctx.getSource())
            .getFirst();
        var currencyCode = ctx.getArgument("currency", String.class);

        taskRunner.runAsync(() -> {
            try {
                var balanceResult = economyService.getAccountBalance(target.getUniqueId(), currencyCode);
                var formattedBalance = balanceResult.currency().format(balanceResult.balance());
                player.sendMessage(Messages.adminBalance(target.getName(), currencyCode, formattedBalance));
            } catch (Exception e) {
                player.sendMessage(exceptionMapper.handleException(e));
            }
        });

        return Command.SINGLE_SUCCESS;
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
