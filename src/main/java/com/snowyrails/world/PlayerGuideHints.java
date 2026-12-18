package com.snowyrails.world;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.world.gen.SnowyPlainsChunkGenerator;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** One quiet chat hint per player; no automatic screen that could interrupt a moving train. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID)
public final class PlayerGuideHints {
    private static final String HINT="SnowyRailsGuideHintV1";
    private PlayerGuideHints(){}
    public static boolean markFirstHint(CompoundTag persisted){
        if(persisted.getBoolean(HINT))return false;
        persisted.putBoolean(HINT,true);return true;
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event){
        if(!(event.getEntity() instanceof ServerPlayer player)
                ||!SnowyPlainsChunkGenerator.isSnowyRailsWorld(player.serverLevel()))return;
        var data=player.getPersistentData();var persisted=data.getCompound(Player.PERSISTED_NBT_TAG);
        if(!markFirstHint(persisted))return;
        data.put(Player.PERSISTED_NBT_TAG,persisted);
        player.sendSystemMessage(Component.translatable("guide.snowyrails.welcome",Component.keybind("key.snowyrails.guide"))
                .withStyle(ChatFormatting.GOLD));
    }
}
