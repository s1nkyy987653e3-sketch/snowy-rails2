package com.snowyrails.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.cold.ColdConstants;
import com.snowyrails.cold.ColdEventHandler;
import com.snowyrails.cold.PlayerColdProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SnowyRailsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ModCommands {
    private ModCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("snowyrails")
                        .then(Commands.literal("cold")
                                .then(Commands.literal("status")
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            player.getCapability(PlayerColdProvider.PLAYER_COLD).ifPresent(data -> {
                                                String current = ColdConstants.formatTicksAsTimer(data.getColdTimerTicks());
                                                String max = ColdConstants.formatDuration(data.getMaxColdTicks() / ColdConstants.TICKS_PER_SECOND);
                                                Component state = data.isKnockedDown()
                                                        ? Component.translatable("command.snowyrails.cold.state.knockdown",
                                                                String.format("%.1f", data.getKnockdownTicksLeft() / (double) ColdConstants.TICKS_PER_SECOND))
                                                        : (data.isCozy()
                                                                ? Component.translatable("command.snowyrails.cold.state.cozy",
                                                                        Component.translatable(data.getCozyReason().getTranslationKey()))
                                                                : Component.translatable("command.snowyrails.cold.state.freezing"));
                                                ctx.getSource().sendSuccess(
                                                        () -> Component.translatable("command.snowyrails.cold.status", current, max, state)
                                                                .withStyle(ChatFormatting.AQUA),
                                                        false
                                                );
                                            });
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(Commands.literal("set")
                                        .requires(src -> src.hasPermission(2))
                                        .then(Commands.argument("seconds", IntegerArgumentType.integer(0, 600))
                                                .executes(ctx -> {
                                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                                    int seconds = IntegerArgumentType.getInteger(ctx, "seconds");
                                                    player.getCapability(PlayerColdProvider.PLAYER_COLD).ifPresent(data -> {
                                                        int maxTicks = ColdEventHandler.calculateMaxColdTicks(player);
                                                        data.setMaxColdTicks(maxTicks);
                                                        data.setInitialized(true);
                                                        if (seconds == 0 && ColdEventHandler.isColdActiveFor(player)) {
                                                            ColdEventHandler.startKnockdown(player, data);
                                                        } else {
                                                            if (data.isKnockedDown()) {
                                                                ColdEventHandler.clearKnockdown(player, data);
                                                            }
                                                            data.setColdTimerTicks(Math.min(maxTicks, seconds * ColdConstants.TICKS_PER_SECOND));
                                                        }
                                                        ColdEventHandler.syncPlayerToAll(player, data);
                                                        ctx.getSource().sendSuccess(
                                                                () -> Component.translatable("command.snowyrails.cold.set",
                                                                                ColdConstants.formatTicksAsTimer(data.getColdTimerTicks()))
                                                                        .withStyle(ChatFormatting.YELLOW),
                                                                false
                                                        );
                                                    });
                                                    return Command.SINGLE_SUCCESS;
                                                }))))
        );
    }
}
