package com.snowyrails.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.block.ThrottleLeverBlock;
import com.snowyrails.cold.ColdConstants;
import com.snowyrails.cold.ColdEventHandler;
import com.snowyrails.cold.PlayerColdProvider;
import com.snowyrails.network.ModNetwork;
import com.snowyrails.network.RadioCommandS2CPacket;
import com.snowyrails.network.TvCommandS2CPacket;
import com.snowyrails.train.ServerTvManager;
import com.snowyrails.progression.ProgressionManager;
import com.snowyrails.progression.ProgressionSavedData;
import com.snowyrails.entity.BanditEntity;
import com.snowyrails.entity.SurvivorEntity;
import com.snowyrails.registry.ModEntities;
import com.snowyrails.registry.ModItems;
import com.snowyrails.train.ServerRadioManager;
import com.snowyrails.train.TrainBuilder;
import com.snowyrails.train.TrainConstants;
import com.snowyrails.train.TrainManager;
import com.snowyrails.train.TrainSavedData;
import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import com.snowyrails.world.RouteConstants;
import com.snowyrails.world.RouteManager;
import com.snowyrails.world.RouteSavedData;
import com.snowyrails.world.gen.SnowyPlainsChunkGenerator;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
                        .then(Commands.literal("mansion")
                                .requires(src->src.hasPermission(2))
                                .then(Commands.literal("lights")
                                        .executes(ctx->com.snowyrails.world.StartingMansion.controlLights(ctx.getSource(),"toggle"))
                                        .then(Commands.literal("on").executes(ctx->com.snowyrails.world.StartingMansion.controlLights(ctx.getSource(),"on")))
                                        .then(Commands.literal("off").executes(ctx->com.snowyrails.world.StartingMansion.controlLights(ctx.getSource(),"off")))
                                        .then(Commands.literal("toggle").executes(ctx->com.snowyrails.world.StartingMansion.controlLights(ctx.getSource(),"toggle"))))
                                .then(Commands.literal("replace")
                                        .executes(ctx->{ctx.getSource().sendFailure(Component.literal("ВНИМАНИЕ: перестроит дом на ЛЕВОМ участке 35x37 у старта, удалит его мебель, содержимое контейнеров и изменения игрока. Сделайте копию мира, выйдите с участка. Подтверждение: /snowyrails mansion replace confirm"));return 0;})
                                        .then(Commands.literal("confirm").executes(ctx->{
                                            var level=ctx.getSource().getLevel();var route=RouteSavedData.get(level);
                                            if(!com.snowyrails.world.StartingMansion.replaceConfirmed(level,route)) {
                                                ctx.getSource().sendFailure(Component.literal("Замена не начата: нужен созданный маршрут, загруженный участок у старта и все игроки вне участка."));return 0;
                                            }
                                            ctx.getSource().sendSuccess(()->Component.literal("Замена особняка запущена. Оставайтесь рядом, но вне участка; будет установлена авторская постройка из snowy_house.schem."),true);return 1;
                                        }))))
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
                                            try { TrainBuilder.validateRemoval(level,TrainSavedData.get(level)); }
                                            catch(IllegalStateException invalid){ctx.getSource().sendFailure(Component.literal(invalid.getMessage()));return 0;}
                                            TrainBuilder.SpawnResult res;
                                            try{res=TrainBuilder.spawnTrain(level,originX,bedY,originZ);}
                                            catch(IllegalStateException refused){ctx.getSource().sendFailure(Component.literal(refused.getMessage()));return 0;}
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
                                            if (SnowyPlainsChunkGenerator.isSnowyRailsWorld(level)) {
                                                ctx.getSource().sendSuccess(
                                                        () -> Component.translatable("message.snowyrails.train.fixed_route")
                                                                .withStyle(ChatFormatting.GRAY), false);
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
                                            try { TrainBuilder.validateRemoval(overworld,data); }
                                            catch(IllegalStateException invalid){ctx.getSource().sendFailure(Component.literal(invalid.getMessage()));return 0;}
                                            try{TrainBuilder.removeExistingTrain(overworld);}
                                            catch(IllegalStateException refused){ctx.getSource().sendFailure(Component.literal(refused.getMessage()));return 0;}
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
                                            Vector3d cab = TrainManager.localToWorldIfResolved(
                                                    overworld, data,
                                                    TrainConstants.CAB_TP_X,
                                                    TrainConstants.CAB_TP_Y,
                                                    TrainConstants.CAB_TP_Z
                                            );
                                            if(cab==null){ctx.getSource().sendFailure(Component.translatable("message.snowyrails.train.position_unavailable"));return 0;}
                                            // Face South (yaw=0) directly toward the locomotive console!
                                            ValkyrienSkiesBridge.clearEntityDragState(player);
                                            player.teleportTo(overworld, cab.x, cab.y, cab.z, 0.0F, 6.0F);
                                            overworld.getChunkSource().move(player);
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.translatable("message.snowyrails.train.teleported")
                                                            .withStyle(ChatFormatting.GOLD),
                                                    false
                                            );
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(Commands.literal("sync")
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            ServerLevel sl = player.serverLevel();
                                            double px=player.getX(),py=player.getY(),pz=player.getZ();
                                            boolean shipSeat=player.getVehicle() instanceof com.snowyrails.entity.TrainSeatEntity bound&&bound.getBoundShipId()>=0;
                                            boolean useCab=shipSeat||ValkyrienSkiesBridge.isPosInShipyard(sl,px,py,pz);
                                            if(useCab){
                                                TrainSavedData data=TrainSavedData.get(sl);
                                                Vector3d cab=TrainManager.localToWorldIfResolved(sl,data,TrainConstants.CAB_TP_X,TrainConstants.CAB_TP_Y,TrainConstants.CAB_TP_Z);
                                                if(cab==null){ctx.getSource().sendFailure(Component.translatable("message.snowyrails.train.position_unavailable"));return 0;}
                                                px=cab.x;py=cab.y;pz=cab.z;
                                            }
                                            // Resolve the destination before dismount/discard/drag cleanup: failure is not recovery.
                                            if(player.getVehicle() instanceof com.snowyrails.entity.TrainSeatEntity seat){
                                                player.stopRiding();
                                                if(player.getVehicle()==seat){ctx.getSource().sendFailure(Component.translatable("message.snowyrails.train.dismount_blocked"));return 0;}
                                                seat.discard();
                                            }
                                            if(!useCab){px=player.getX();py=player.getY();pz=player.getZ();} // Keep the ordinary aisle dismount result.
                                            ValkyrienSkiesBridge.clearEntityDragState(player);
                                            player.teleportTo(sl, px, py, pz, player.getYRot(), player.getXRot());
                                            sl.getChunkSource().move(player);
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.translatable("command.snowyrails.train.synced")
                                                            .withStyle(ChatFormatting.GREEN),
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
                        .then(Commands.literal("progression")
                                .then(Commands.literal("status")
                                        .executes(ctx -> {
                                            ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                                            if (overworld == null) return 0;
                                            ProgressionSavedData prog = ProgressionSavedData.get(overworld);
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.translatable("command.snowyrails.prog.status",
                                                                    Component.translatable(prog.getStage().getTitleKey()),
                                                                    ProgressionSavedData.countBits(prog.getTier2Mask()),
                                                                    ProgressionSavedData.countBits(prog.getTier3Mask()),
                                                                    ProgressionSavedData.countBits(prog.getTier4Mask()))
                                                            .withStyle(ChatFormatting.GOLD),
                                                    false
                                            );
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(Commands.literal("reset")
                                        .requires(src -> src.hasPermission(2))
                                        .executes(ctx -> {
                                            ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                                            if (overworld == null) return 0;
                                            ProgressionSavedData prog = ProgressionSavedData.get(overworld);
                                            prog.forceSetStage(0);
                                            RouteManager.syncAllBuiltGates(overworld, 0, false);
                                            ProgressionManager.broadcastAll(ctx.getSource().getServer(), prog);
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.translatable("command.snowyrails.prog.set",
                                                                    0, Component.translatable(prog.getStage().getTitleKey()))
                                                            .withStyle(ChatFormatting.YELLOW),
                                                    true
                                            );
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(Commands.literal("set")
                                        .requires(src -> src.hasPermission(2))
                                        .then(Commands.argument("stage", IntegerArgumentType.integer(0, 3))
                                                .executes(ctx -> {
                                                    ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                                                    if (overworld == null) return 0;
                                                    int st = IntegerArgumentType.getInteger(ctx, "stage");
                                                    ProgressionSavedData prog = ProgressionSavedData.get(overworld);
                                                    prog.forceSetStage(st);
                                                    RouteManager.syncAllBuiltGates(overworld, st, true);
                                                    ProgressionManager.broadcastAll(ctx.getSource().getServer(), prog);
                                                    ctx.getSource().sendSuccess(
                                                            () -> Component.translatable("command.snowyrails.prog.set",
                                                                            st, Component.translatable(prog.getStage().getTitleKey()))
                                                                    .withStyle(ChatFormatting.YELLOW),
                                                            true
                                                    );
                                                    return Command.SINGLE_SUCCESS;
                                                })))
                                .then(Commands.literal("kit")
                                        .requires(src -> src.hasPermission(2))
                                        .then(Commands.literal("station1").executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            giveOrDrop(p, new ItemStack(ModItems.WOLF_PELT.get(), 11));
                                            giveOrDrop(p, new ItemStack(ModItems.THICK_FABRIC.get(), 13));
                                            giveOrDrop(p, new ItemStack(ModItems.SCRAP_METAL.get(), 12));
                                            giveOrDrop(p, new ItemStack(ModItems.TRAIN_COAL.get(), 4));
                                            ctx.getSource().sendSuccess(() -> Component.translatable("command.snowyrails.prog.kit", "station1")
                                                    .withStyle(ChatFormatting.GREEN), false);
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                        .then(Commands.literal("station2").executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            giveOrDrop(p, new ItemStack(ModItems.THERMAL_LINING.get(), 12));
                                            giveOrDrop(p, new ItemStack(ModItems.REINFORCED_CLOTH.get(), 13));
                                            giveOrDrop(p, new ItemStack(ModItems.COPPER_WIRING.get(), 10));
                                            giveOrDrop(p, new ItemStack(ModItems.SCRAP_METAL.get(), 8));
                                            ctx.getSource().sendSuccess(() -> Component.translatable("command.snowyrails.prog.kit", "station2")
                                                    .withStyle(ChatFormatting.AQUA), false);
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                        .then(Commands.literal("station3").executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            giveOrDrop(p, new ItemStack(ModItems.POLAR_MEMBRANE.get(), 13));
                                            giveOrDrop(p, new ItemStack(ModItems.HEATING_COIL.get(), 10));
                                            giveOrDrop(p, new ItemStack(ModItems.CRYO_ALLOY.get(), 20));
                                            giveOrDrop(p, new ItemStack(ModItems.COPPER_WIRING.get(), 6));
                                            giveOrDrop(p, new ItemStack(ModItems.SCRAP_METAL.get(), 10));
                                            ctx.getSource().sendSuccess(() -> Component.translatable("command.snowyrails.prog.kit", "station3")
                                                    .withStyle(ChatFormatting.LIGHT_PURPLE), false);
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                        .then(Commands.literal("loot").executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            giveOrDrop(p, new ItemStack(ModItems.BANDAGE.get(), 4));
                                            giveOrDrop(p, new ItemStack(ModItems.MEDKIT.get(), 2));
                                            giveOrDrop(p, new ItemStack(ModItems.ARMY_MEDKIT.get(), 2));
                                            giveOrDrop(p, new ItemStack(ModItems.TRAIN_COAL.get(), 8));
                                            giveOrDrop(p, new ItemStack(ModItems.COAL_BRIQUETTE.get(), 2));
                                            giveOrDrop(p, new ItemStack(ModItems.CROWBAR.get(), 1));
                                            giveOrDrop(p, new ItemStack(ModItems.FIRE_AXE.get(), 1));
                                            giveOrDrop(p, new ItemStack(ModItems.ICE_PICK.get(), 1));
                                            giveOrDrop(p, new ItemStack(ModItems.SCRAP_PISTOL.get(), 1));
                                            giveOrDrop(p, new ItemStack(ModItems.HUNTING_RIFLE.get(), 1));
                                            giveOrDrop(p, new ItemStack(ModItems.AUTOMATIC_RIFLE.get(), 1));
                                            giveOrDrop(p, new ItemStack(ModItems.AMMO_BULLET.get(), 48));
                                            giveOrDrop(p, new ItemStack(Items.GUNPOWDER, 8));
                                            ctx.getSource().sendSuccess(() -> Component.translatable("command.snowyrails.prog.kit", "loot")
                                                    .withStyle(ChatFormatting.GOLD), false);
                                            return Command.SINGLE_SUCCESS;
                                        }))))
                        .then(Commands.literal("radio")
                                .then(Commands.literal("folder")
                                        .executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            ModNetwork.sendToPlayer(p, new RadioCommandS2CPacket(RadioCommandS2CPacket.ACTION_FOLDER));
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(Commands.literal("list")
                                        .executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            ModNetwork.sendToPlayer(p, new RadioCommandS2CPacket(RadioCommandS2CPacket.ACTION_LIST));
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(Commands.literal("reload")
                                        .executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            ModNetwork.sendToPlayer(p, new RadioCommandS2CPacket(RadioCommandS2CPacket.ACTION_RELOAD));
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(Commands.literal("stop")
                                        .executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            ServerRadioManager.stopAll(p.serverLevel());
                                            ModNetwork.sendToPlayer(p, new RadioCommandS2CPacket(RadioCommandS2CPacket.ACTION_STOP_ALL));
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.translatable("command.snowyrails.radio.stopped")
                                                            .withStyle(ChatFormatting.GRAY),
                                                    false
                                            );
                                            return Command.SINGLE_SUCCESS;
                                        })))
                        .then(Commands.literal("tv")
                                .then(Commands.literal("folder")
                                        .executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            ModNetwork.sendToPlayer(p, new TvCommandS2CPacket(TvCommandS2CPacket.ACTION_FOLDER));
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(Commands.literal("list")
                                        .executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            ModNetwork.sendToPlayer(p, new TvCommandS2CPacket(TvCommandS2CPacket.ACTION_LIST));
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(Commands.literal("reload")
                                        .executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            ModNetwork.sendToPlayer(p, new TvCommandS2CPacket(TvCommandS2CPacket.ACTION_RELOAD));
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(Commands.literal("stop")
                                        .executes(ctx -> {
                                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                                            ServerTvManager.stopAll(p.serverLevel());
                                            ModNetwork.sendToPlayer(p, new TvCommandS2CPacket(TvCommandS2CPacket.ACTION_STOP_ALL));
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.translatable("command.snowyrails.tv.stopped")
                                                            .withStyle(ChatFormatting.GRAY),
                                                    false
                                            );
                                            return Command.SINGLE_SUCCESS;
                                        })))
                        .then(Commands.literal("station")
                                .then(Commands.literal("list")
                                        .executes(ctx -> {
                                            ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                                            if (overworld == null) return 0;
                                            TrainSavedData train = TrainSavedData.get(overworld);
                                            RouteSavedData route = RouteManager.ensureInitialized(overworld, train);
                                            int stage = ProgressionSavedData.get(overworld).getStageLevel();
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.translatable("command.snowyrails.station.list_header")
                                                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                                                    false
                                            );
                                            for (RouteConstants.StationSpec st : RouteConstants.STATIONS) {
                                                int wz = route.isInitialized() ? st.worldZ(route.getOriginZ()) : st.zOffset();
                                                boolean built = route.isStationBuilt(st.number());
                                                boolean unlocked = stage >= st.requiredStage();
                                                String statusKey = built
                                                        ? "command.snowyrails.station.status.built"
                                                        : (unlocked
                                                            ? "command.snowyrails.station.status.open"
                                                            : "command.snowyrails.station.status.locked");
                                                ChatFormatting col = built ? ChatFormatting.GREEN : (unlocked ? ChatFormatting.YELLOW : ChatFormatting.RED);
                                                ctx.getSource().sendSuccess(
                                                        () -> Component.translatable(
                                                                "command.snowyrails.station.list_row",
                                                                st.number(),
                                                                Component.translatable(st.nameKey()),
                                                                wz,
                                                                Component.translatable(statusKey)
                                                        ).withStyle(col),
                                                        false
                                                );
                                            }
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(Commands.literal("village_rebuild")
                                        .requires(src -> src.hasPermission(2))
                                        .executes(ctx -> {
                                            ctx.getSource().sendFailure(Component.literal("ВНИМАНИЕ: заменяет застройку станции 2, включая блоки игрока. Сделайте копию мира и выйдите из домов. Контейнеры сохраняются на прежних местах. Подтверждение: /snowyrails station village_rebuild confirm"));
                                            return 0;
                                        })
                                        .then(Commands.literal("confirm").executes(ctx -> {
                                            ServerLevel world=ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                                            boolean ok=world!=null&&com.snowyrails.world.VillageRebuild.rebuild(world);
                                            if(ok)ctx.getSource().sendSuccess(()->Component.literal("Деревня перестроена. Контейнеры и их содержимое сохранены на исходных координатах."),true);
                                            else ctx.getSource().sendFailure(Component.literal("Станция 2 должна быть построена, а вся деревня загружена. Подойдите к станции и увеличьте дальность загрузки."));
                                            return ok?1:0;
                                        })))
                                .then(Commands.literal("build")
                                        .requires(src -> src.hasPermission(2))
                                        .then(Commands.argument("num", IntegerArgumentType.integer(1, 4))
                                                .executes(ctx -> {
                                                    ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                                                    if (overworld == null) return 0;
                                                    int num = IntegerArgumentType.getInteger(ctx, "num");
                                                    BlockPos pos = RouteManager.forceBuildStation(overworld, num);
                                                    RouteConstants.StationSpec st = RouteConstants.getStation(num);
                                                    if (pos == null || st == null) return 0;
                                                    TrainManager.broadcastTrainState(overworld, TrainSavedData.get(overworld));
                                                    ctx.getSource().sendSuccess(
                                                            () -> Component.translatable(
                                                                    "command.snowyrails.station.built",
                                                                    num,
                                                                    Component.translatable(st.nameKey()),
                                                                    pos.getX(), pos.getY(), pos.getZ()
                                                            ).withStyle(ChatFormatting.GREEN),
                                                            true
                                                    );
                                                    return Command.SINGLE_SUCCESS;
                                                })))
                                .then(Commands.literal("tp")
                                        .requires(src -> src.hasPermission(2))
                                        .then(Commands.argument("num", IntegerArgumentType.integer(1, 4))
                                                .executes(ctx -> {
                                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                                    ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                                                    if (overworld == null) return 0;
                                                    int num = IntegerArgumentType.getInteger(ctx, "num");
                                                    BlockPos pos = RouteManager.forceBuildStation(overworld, num);
                                                    RouteConstants.StationSpec st = RouteConstants.getStation(num);
                                                    if (pos == null || st == null) return 0;
                                                    TrainManager.broadcastTrainState(overworld, TrainSavedData.get(overworld));
                                                    // Face the Station 1 descent and apartment block rather than the rails.
                                                    float yaw = num == 1 ? -90.0F : 90.0F;
                                                    p.teleportTo(overworld, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, yaw, 0.0F);
                                                    ctx.getSource().sendSuccess(
                                                            () -> Component.translatable(
                                                                    "command.snowyrails.station.teleported",
                                                                    num,
                                                                    Component.translatable(st.nameKey())
                                                            ).withStyle(ChatFormatting.GOLD),
                                                            true
                                                    );
                                                    return Command.SINGLE_SUCCESS;
                                                }))))
                        .then(Commands.literal("world")
                                .then(Commands.literal("snowfall")
                                        .requires(src -> src.hasPermission(2))
                                        .then(Commands.literal("on")
                                                .executes(ctx -> {
                                                    ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                                                    if (overworld == null) return 0;
                                                    RouteSavedData.get(overworld).setSnowfallEnabled(true);
                                                    TrainManager.broadcastTrainState(overworld, TrainSavedData.get(overworld));
                                                    ctx.getSource().sendSuccess(
                                                            () -> Component.translatable("command.snowyrails.world.snowfall_on")
                                                                    .withStyle(ChatFormatting.AQUA),
                                                            true
                                                    );
                                                    return Command.SINGLE_SUCCESS;
                                                }))
                                        .then(Commands.literal("off")
                                                .executes(ctx -> {
                                                    ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                                                    if (overworld == null) return 0;
                                                    RouteSavedData.get(overworld).setSnowfallEnabled(false);
                                                    TrainManager.broadcastTrainState(overworld, TrainSavedData.get(overworld));
                                                    ctx.getSource().sendSuccess(
                                                            () -> Component.translatable("command.snowyrails.world.snowfall_off")
                                                                    .withStyle(ChatFormatting.GRAY),
                                                            true
                                                    );
                                                    return Command.SINGLE_SUCCESS;
                                                }))))
                        .then(Commands.literal("poi")
                                .then(Commands.literal("list")
                                        .executes(ctx -> listPoisCmd(ctx.getSource(), -1))
                                        .then(Commands.literal("ruined")
                                                .executes(ctx -> listPoisCmd(ctx.getSource(), RouteConstants.POI_KIND_RUINED_HOUSE)))
                                        .then(Commands.literal("survivor")
                                                .executes(ctx -> listPoisCmd(ctx.getSource(), RouteConstants.POI_KIND_SURVIVOR_HOUSE)))
                                        .then(Commands.literal("panel")
                                                .executes(ctx -> listPoisCmd(ctx.getSource(), RouteConstants.POI_KIND_PANEL_BLOCK)))
                                        .then(Commands.literal("city")
                                                .executes(ctx -> listPoisCmd(ctx.getSource(), RouteConstants.POI_KIND_RUINED_CITY)))
                                        .then(Commands.literal("micro")
                                                .executes(ctx -> listPoisCmd(ctx.getSource(), RouteConstants.POI_KIND_MICRO_RUIN))))
                                .then(Commands.literal("tp")
                                        .requires(src -> src.hasPermission(2))
                                        .then(Commands.argument("id", IntegerArgumentType.integer(0, 500))
                                                .executes(ctx -> {
                                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                                    ServerLevel overworld = ctx.getSource().getServer().getLevel(Level.OVERWORLD);
                                                    if (overworld == null) return 0;
                                                    int id = IntegerArgumentType.getInteger(ctx, "id");
                                                    BlockPos pos = RouteManager.forceBuildPoi(overworld, id);
                                                    if (pos == null) {
                                                        ctx.getSource().sendFailure(Component.translatable("command.snowyrails.poi.not_found", id));
                                                        return 0;
                                                    }
                                                    TrainManager.broadcastTrainState(overworld, TrainSavedData.get(overworld));
                                                    p.teleportTo(overworld, pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, 0.0F, 0.0F);
                                                    ctx.getSource().sendSuccess(
                                                            () -> Component.translatable("command.snowyrails.poi.teleported", id, pos.getX(), pos.getY(), pos.getZ())
                                                                    .withStyle(ChatFormatting.GOLD),
                                                            true
                                                    );
                                                    return Command.SINGLE_SUCCESS;
                                                }))))
                        .then(Commands.literal("yeti")
                                .then(Commands.literal("spawn")
                                        .requires(src -> src.hasPermission(2))
                                        .executes(ctx -> {
                                            ServerLevel level = ctx.getSource().getPlayerOrException().serverLevel();
                                            RouteSavedData route = RouteSavedData.get(level);
                                            if (!route.isInitialized()) {
                                                ctx.getSource().sendFailure(Component.translatable(
                                                        "command.snowyrails.yeti.no_route"));
                                                return 0;
                                            }
                                            com.snowyrails.entity.YetiBossEntity yeti =
                                                    com.snowyrails.entity.YetiBossEntity.spawn(level,
                                                            net.minecraft.world.phys.Vec3.atBottomCenterOf(
                                                                    com.snowyrails.world.YetiEncounter.lairCentre(
                                                                            route.getOriginX(), route.getBedY(),
                                                                            route.getOriginZ())),
                                                            180.0F, true);
                                            if (yeti == null) {
                                                return 0;
                                            }
                                            yeti.setRouteGuardian(true);
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.translatable("command.snowyrails.yeti.spawned",
                                                            com.snowyrails.world.YetiEncounter.DRIFT_OFFSET)
                                                            .withStyle(ChatFormatting.RED),
                                                    true);
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(Commands.literal("status")
                                        .executes(ctx -> {
                                            ServerLevel level = ctx.getSource().getPlayerOrException().serverLevel();
                                            RouteSavedData route = RouteSavedData.get(level);
                                            boolean defeated = route.isYetiDefeated();
                                            Component state = Component.translatable(defeated
                                                    ? "command.snowyrails.yeti.state.defeated"
                                                    : "command.snowyrails.yeti.state.blocking");
                                            ctx.getSource().sendSuccess(
                                                    () -> Component.translatable("command.snowyrails.yeti.status",
                                                            state).withStyle(ChatFormatting.AQUA), false);
                                            return Command.SINGLE_SUCCESS;
                                        }))
                                .then(Commands.literal("kill")
                                        .requires(src -> src.hasPermission(2))
                                        .executes(ctx -> {
                                            ServerLevel level = ctx.getSource().getPlayerOrException().serverLevel();
                                            RouteSavedData route = RouteSavedData.get(level);
                                            com.snowyrails.entity.YetiBossEntity yeti =
                                                    com.snowyrails.world.YetiEncounter.findGuardian(level, route);
                                            if (yeti == null) {
                                                return 0;
                                            }
                                            yeti.hurt(level.damageSources().genericKill(), Float.MAX_VALUE);
                                            return Command.SINGLE_SUCCESS;
                                        })))
                        .then(Commands.literal("bandit")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.literal("spawn")
                                        .executes(ctx -> spawnBanditCmd(ctx.getSource(), 1))
                                        .then(Commands.argument("tier", IntegerArgumentType.integer(1, 4))
                                                .executes(ctx -> spawnBanditCmd(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "tier"))))))
                        .then(Commands.literal("survivor")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.literal("spawn")
                                        .executes(ctx -> spawnSurvivorCmd(ctx.getSource(), -1))
                                        .then(Commands.argument("variant", IntegerArgumentType.integer(0, SurvivorEntity.VARIANT_COUNT - 1))
                                                .executes(ctx -> spawnSurvivorCmd(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "variant")))))
                                .then(Commands.literal("trader")
                                        .then(Commands.literal("fuel")
                                                .executes(ctx -> spawnTraderCmd(ctx.getSource(), SurvivorEntity.ROLE_TRADER_FUEL, 0)))
                                        .then(Commands.literal("medic")
                                                .executes(ctx -> spawnTraderCmd(ctx.getSource(), SurvivorEntity.ROLE_TRADER_MEDIC, 1)))
                                        .then(Commands.literal("gear")
                                                .executes(ctx -> spawnTraderCmd(ctx.getSource(), SurvivorEntity.ROLE_TRADER_GEAR, 2)))))
        );
    }

    private static int listPoisCmd(net.minecraft.commands.CommandSourceStack source, int filterKind) {
        ServerLevel overworld = source.getServer().getLevel(Level.OVERWORLD);
        if (overworld == null) return 0;
        TrainSavedData train = TrainSavedData.get(overworld);
        RouteSavedData route = RouteManager.ensureInitialized(overworld, train);
        double refZ = source.getPosition().z;
        int oz = route.isInitialized() ? route.getOriginZ() : 0;
        source.sendSuccess(
                () -> Component.translatable("command.snowyrails.poi.list_header")
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.BOLD),
                false
        );
        int shown = 0;
        for (RouteConstants.PoiSpec poi : route.getPois()) {
            if (poi.distant()) continue;
            if (filterKind >= 0 && poi.kind() != filterKind) continue;
            int wz = poi.worldZ(oz);
            if (wz < refZ - 600 && shown == 0) continue;
            String kindKey = RouteConstants.poiKindLangKey(poi.kind());
            boolean built = route.isPoiBuilt(poi.id());
            ChatFormatting color = built ? ChatFormatting.GREEN : switch (poi.kind()) {
                case RouteConstants.POI_KIND_SURVIVOR_HOUSE -> ChatFormatting.GOLD;
                case RouteConstants.POI_KIND_RUINED_CITY -> ChatFormatting.RED;
                case RouteConstants.POI_KIND_PANEL_BLOCK -> ChatFormatting.YELLOW;
                case RouteConstants.POI_KIND_MICRO_RUIN -> ChatFormatting.AQUA;
                default -> ChatFormatting.GRAY;
            };
            source.sendSuccess(
                    () -> Component.translatable(
                            "command.snowyrails.poi.list_row",
                            poi.id(),
                            Component.translatable(kindKey),
                            wz,
                            poi.sideX(),
                            poi.tier(),
                            built ? "✓" : "…"
                    ).withStyle(color),
                    false
            );
            if (++shown >= 12) break;
        }
        return Command.SINGLE_SUCCESS;
    }

    private static int spawnSurvivorCmd(net.minecraft.commands.CommandSourceStack source, int variant) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = source.getPlayerOrException();
        ServerLevel level = p.serverLevel();
        SurvivorEntity survivor = ModEntities.SURVIVOR.get().create(level);
        if (survivor == null) return 0;
        net.minecraft.world.phys.Vec3 look = p.getLookAngle();
        BlockPos pos = BlockPos.containing(p.getX() + look.x * 3.0, p.getY(), p.getZ() + look.z * 3.0);
        int v = variant < 0 ? level.random.nextInt(SurvivorEntity.VARIANT_COUNT) : variant;
        survivor.moveTo(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, p.getYRot() + 180.0F, 0.0F);
        survivor.configureForHouse(pos, 5, v);
        level.addFreshEntity(survivor);
        source.sendSuccess(
                () -> Component.translatable("command.snowyrails.survivor.spawned", v).withStyle(ChatFormatting.GOLD),
                true
        );
        return Command.SINGLE_SUCCESS;
    }

    private static int spawnTraderCmd(net.minecraft.commands.CommandSourceStack source, int role, int variant) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = source.getPlayerOrException();
        ServerLevel level = p.serverLevel();
        SurvivorEntity trader = ModEntities.SURVIVOR.get().create(level);
        if (trader == null) return 0;
        net.minecraft.world.phys.Vec3 look = p.getLookAngle();
        BlockPos pos = BlockPos.containing(p.getX() + look.x * 3.0, p.getY(), p.getZ() + look.z * 3.0);
        trader.moveTo(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, p.getYRot() + 180.0F, 0.0F);
        trader.configureForDepot(pos, 1, variant, role);
        level.addFreshEntity(trader);
        Component label = trader.getCustomName() != null ? trader.getCustomName() : trader.getName();
        source.sendSuccess(
                () -> Component.translatable("command.snowyrails.survivor.trader_spawned", label).withStyle(ChatFormatting.GOLD),
                true
        );
        return Command.SINGLE_SUCCESS;
    }

    private static int spawnBanditCmd(net.minecraft.commands.CommandSourceStack source, int tier) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = source.getPlayerOrException();
        ServerLevel level = p.serverLevel();
        BanditEntity bandit = ModEntities.BANDIT.get().create(level);
        if (bandit == null) return 0;
        net.minecraft.world.phys.Vec3 look = p.getLookAngle();
        BlockPos pos = BlockPos.containing(p.getX() + look.x * 4.0, p.getY(), p.getZ() + look.z * 4.0);
        bandit.moveTo(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, p.getYRot() + 180.0F, 0.0F);
        bandit.configureForStation(pos, 14, tier, level.random);
        level.addFreshEntity(bandit);
        source.sendSuccess(
                () -> Component.translatable("command.snowyrails.bandit.spawned", tier).withStyle(ChatFormatting.RED),
                true
        );
        return Command.SINGLE_SUCCESS;
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
