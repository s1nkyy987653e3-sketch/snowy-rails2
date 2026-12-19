package com.snowyrails.world;
import com.snowyrails.SnowyRailsMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
/** Protect campaign construction from hand/tool mining. Creative developer worlds remain editable. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID)
public final class CampaignBlockRules {
    private CampaignBlockRules(){}
    public static boolean protectedPlayer(ServerPlayer player){
        var overworld=player.server.getLevel(net.minecraft.world.level.Level.OVERWORLD);
        return !player.isCreative()&&!player.isSpectator()&&overworld!=null&&RouteSavedData.get(overworld).isInitialized();
    }
    @SubscribeEvent public static void breakBlock(BlockEvent.BreakEvent event){
        if(event.getPlayer() instanceof ServerPlayer p&&protectedPlayer(p))event.setCanceled(true);
    }
    public static boolean bulletGlass(BlockState state){
        // Only vanilla glass families: never custom machinery, hull or lights.
        return state.is(Tags.Blocks.GLASS_COLORLESS)||state.is(Tags.Blocks.GLASS_PANES_COLORLESS)
                ||state.getBlock() instanceof net.minecraft.world.level.block.StainedGlassBlock
                ||state.getBlock() instanceof net.minecraft.world.level.block.StainedGlassPaneBlock;
    }
}
