package com.snowyrails.item;

import com.snowyrails.train.TrainBuilder;
import com.snowyrails.world.gen.SnowyPlainsChunkGenerator;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class TrainDeployerItem extends Item {
    public TrainDeployerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel) || serverLevel.dimension() != Level.OVERWORLD) {
            Player player = ctx.getPlayer();
            if (player != null) {
                player.sendSystemMessage(Component.translatable("message.snowyrails.train.overworld_only")
                        .withStyle(ChatFormatting.RED));
            }
            return InteractionResult.FAIL;
        }

        BlockPos clicked = ctx.getClickedPos();
        int originX = clicked.getX();
        int bedY = SnowyPlainsChunkGenerator.isSnowyRailsWorld(serverLevel)
                ? SnowyPlainsChunkGenerator.GROUND_Y
                : clicked.getY();
        int originZ = clicked.getZ();

        TrainBuilder.SpawnResult result;
        try{result=TrainBuilder.spawnTrain(serverLevel,originX,bedY,originZ);}
        catch(IllegalStateException refused){
            if(ctx.getPlayer()!=null)ctx.getPlayer().sendSystemMessage(Component.literal(refused.getMessage()).withStyle(ChatFormatting.RED));
            return InteractionResult.FAIL;
        }
        serverLevel.playSound(null, clicked, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.9F, 0.85F);

        Player player = ctx.getPlayer();
        if (player != null) {
            if (result.assembledWithVS()) {
                player.sendSystemMessage(Component.translatable("message.snowyrails.train.spawned_vs", result.shipId())
                        .withStyle(ChatFormatting.GREEN));
            } else {
                player.sendSystemMessage(Component.translatable("message.snowyrails.train.spawned_static")
                        .withStyle(ChatFormatting.GOLD));
            }
            if (SnowyPlainsChunkGenerator.isSnowyRailsWorld(serverLevel)) {
                player.sendSystemMessage(Component.translatable("message.snowyrails.train.fixed_route")
                        .withStyle(ChatFormatting.GRAY));
            }
            player.sendSystemMessage(Component.translatable("message.snowyrails.train.tp_hint")
                    .withStyle(ChatFormatting.GRAY));
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.snowyrails.train_deployer.line1").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.snowyrails.train_deployer.line2").withStyle(ChatFormatting.GRAY));
    }
}
