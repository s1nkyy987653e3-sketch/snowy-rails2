package com.snowyrails.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.block.ThrottleLeverBlock;
import com.snowyrails.cold.ColdConstants;
import com.snowyrails.cold.ColdEventHandler;
import com.snowyrails.cold.PlayerColdProvider;
import com.snowyrails.train.TrainBuilder;
import com.snowyrails.train.TrainConstants;
import com.snowyrails.train.TrainManager;
import com.snowyrails.train.TrainSavedData;
import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3d;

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
                        .then(Commands.literal("train")
                                .then(Commands.literal("spawn")
                                        .requires(src -> src.hasPermission(2))
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            ServerLevel level = player.serverLevel();
                                            if (level.dimension() != Level.OVERWORLD) {
                                                ctx.getSource().sendFailure(Component.translatable("message.snowyrails.train.overworld_only"));
                                                return 0;
                                            }
                                            int originX = player.getBlockX() + 7;
                                            int bedY = player.getBlockY() - 1;
                                            int originZ = player.getBlockZ();
                                            TrainBuilder.SpawnResult res = TrainBuilder.spawnTrain(level, originX, bedY, originZ);
                                            if (res.assembledWithVS()) {
                                                ctx.getSource().sendSuccess(
                                                        () -> Component.translatable("message.snowyrails.train.spawned_vs", res.shipId())
                                                                .withStyle(ChatFormatting.GREEN),
                                                        true
                                                );
                                            } else {
                                                ctx.getSource().sendSuccess(
                                                        () -> Component.translatable("message.snowyrails.train.spawned_static")
                                                                .withStyle(ChatFormatting.GOLD),
                                                        true
                                                );
                                            }
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.translatable("message.snowyrails.train.tp_hint")
                                                            .withStyle(ChatFormatting.GRAY),
                                                    false
                                            );
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(Commands.literal("remove")
                                        .requires(src -> src.hasPermission(2))
                                        .executes(ctx -> {
                                            ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                                            if (overworld == null) {
                                                return 0;
                                            }
                                            TrainSavedData data = TrainSavedData.get(overworld);
                                            if (!data.hasTrain()) {
                                                ctx.getSource().sendFailure(Component.translatable("message.snowyrails.train.not_spawned"));
                                                return 0;
                                            }
                                            TrainBuilder.removeExistingTrain(overworld);
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.translatable("message.snowyrails.train.removed")
                                                            .withStyle(ChatFormatting.YELLOW),
                                                    true
                                            );
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(Commands.literal("tp")
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                                            if (overworld == null) {
                                                return 0;
                                            }
                                            TrainSavedData data = TrainSavedData.get(overworld);
                                            if (!data.hasTrain()) {
                                                ctx.getSource().sendFailure(Component.translatable("message.snowyrails.train.not_spawned"));
                                                return 0;
                                            }
                                            Vector3d cab = TrainManager.localToWorld(
                                                    overworld, data,
                                                    TrainConstants.CAB_TP_X,
                                                    TrainConstants.CAB_TP_Y,
                                                    TrainConstants.CAB_TP_Z
                                            );
                                            // Face South (yaw=0) directly toward the locomotive console!
                                            player.teleportTo(overworld, cab.x, cab.y, cab.z, 0.0F, 6.0F);
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.translatable("message.snowyrails.train.teleported")
                                                            .withStyle(ChatFormatting.GOLD),
                                                    false
                                            );
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(Commands.literal("coal")
                                        .requires(src -> src.hasPermission(2))
                                        .then(Commands.argument("percent", IntegerArgumentType.integer(0, 100))
                                                .executes(ctx -> {
                                                    ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                                                    if (overworld == null) {
                                                        return 0;
                                                    }
                                                    int pct = IntegerArgumentType.getInteger(ctx, "percent");
                                                    TrainSavedData data = TrainSavedData.get(overworld);
                                                    int ticks = Math.round(TrainConstants.MAX_COAL_TICKS * (pct / 100.0F));
                                                    data.setCoalTicks(ticks);
                                                    TrainManager.syncFireboxLitState(overworld, data, ticks > 0);
                                                    TrainManager.broadcastTrainState(overworld, data);
                                                    ctx.getSource().sendSuccess(
                                                            () -> Component.translatable("command.snowyrails.train.coal_set", pct)
                                                                    .withStyle(ChatFormatting.GOLD),
                                                            true
                                                    );
                                                    return Command.SINGLE_SUCCESS;
                                                })))
                                .then(Commands.literal("extend")
                                        .requires(src -> src.hasPermission(2))
                                        .then(Commands.argument("blocks", IntegerArgumentType.integer(16, 1000))
                                                .executes(ctx -> {
                                                    ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                                                    if (overworld == null) {
                                                        return 0;
                                                    }
                                                    TrainSavedData data = TrainSavedData.get(overworld);
                                                    if (!data.hasTrain()) {
                                                        ctx.getSource().sendFailure(Component.translatable("message.snowyrails.train.not_spawned"));
                                                        return 0;
                                                    }
                                                    int blocks = IntegerArgumentType.getInteger(ctx, "blocks");
                                                    int start = data.getTrackMaxZ() + 1;
                                                    int end = data.getTrackMaxZ() + blocks;
                                                    TrainBuilder.layTrackSegment(overworld, data.getTrackOriginX(), data.getTrackBedY(), start, end, true);
                                                    data.setTrackMaxZ(end);
                                                    ctx.getSource().sendSuccess(
                                                            () -> Component.translatable("command.snowyrails.train.extended", blocks, end)
                                                                    .withStyle(ChatFormatting.GREEN),
                                                            true
                                                    );
                                                    return Command.SINGLE_SUCCESS;
                                                })))
                                .then(Commands.literal("status")
                                        .executes(ctx -> {
                                            ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                                            if (overworld == null) {
                                                return 0;
                                            }
                                            TrainSavedData data = TrainSavedData.get(overworld);
                                            if (!data.hasTrain()) {
                                                ctx.getSource().sendFailure(Component.translatable("message.snowyrails.train.not_spawned"));
                                                return 0;
                                            }
                                            double kmh = TrainConstants.metersPerSecToKmh(data.getCurrentSpeed());
                                            int coalPct = Math.round(data.getCoalFraction() * 100.0F);
                                            String vsInfo = data.isVsAssembled() && ValkyrienSkiesBridge.isAvailable()
                                                    ? ValkyrienSkiesBridge.getDetectedMode() + " #" + data.getShipId()
                                                    : "Static (no VS2)";
                                            Component brakeState = Component.translatable(data.isBrakeEngaged()
                                                    ? "train.snowyrails.brake.on" : "train.snowyrails.brake.off");
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.translatable("command.snowyrails.train.status",
                                                                    String.format("%.1f", kmh),
                                                                    ThrottleLeverBlock.throttleLabel(data.getThrottleLevel()),
                                                                    brakeState,
                                                                    coalPct,
                                                                    vsInfo)
                                                            .withStyle(ChatFormatting.GOLD),
                                                    false
                                            );
                                            return Command.SINGLE_SUCCESS;
                                        })))
        );
    }
}
