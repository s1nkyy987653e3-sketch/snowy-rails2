package com.snowyrails.world.gen;

import com.snowyrails.menu.TrainWorkbenchMenu;
import com.snowyrails.network.CraftRecipeC2SPacket;
import com.snowyrails.progression.ProgressionSavedData;
import com.snowyrails.registry.ModBlocks;
import com.snowyrails.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("snowyrails")
@PrefixGameTestTemplate(false)
public class WorkbenchSessionGameTests {
    private static void check(boolean ok,String message){if(!ok)throw new IllegalStateException(message);}
    private static void pass(GameTestHelper h,String name){h.succeed();System.out.println("SNOWYRAILS_GAME_TEST_PASS "+name);}
    private static final class Fixture implements AutoCloseable {
        final net.minecraft.server.level.ServerLevel level;final BlockPos pos,other;
        final net.minecraftforge.common.util.FakePlayer player;final ProgressionSavedData oldProgress;
        final java.util.Map<BlockPos,net.minecraft.world.level.block.state.BlockState> blocks=new java.util.HashMap<>();
        Fixture(GameTestHelper h){
            level=h.getLevel();pos=h.absolutePos(new BlockPos(1,3,1));other=pos.offset(2,0,0);
            oldProgress=ProgressionSavedData.get(level);level.getDataStorage().set("snowyrails_progression",new ProgressionSavedData());
            put(pos,ModBlocks.TRAIN_WORKBENCH.get().defaultBlockState());put(other,ModBlocks.TRAIN_WORKBENCH.get().defaultBlockState());
            player=new net.minecraftforge.common.util.FakePlayer(level,new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"sr_craft_session"));
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);player.setPos(pos.getX()+.5,pos.getY(),pos.getZ()+.5);level.addNewPlayer(player);
            player.getInventory().setItem(0,new ItemStack(ModItems.SCRAP_METAL.get(),16));
            player.getInventory().setItem(1,new ItemStack(net.minecraft.world.item.Items.GUNPOWDER,8));
        }
        void put(BlockPos p,net.minecraft.world.level.block.state.BlockState state){blocks.putIfAbsent(p,level.getBlockState(p));level.setBlock(p,state,18);}
        TrainWorkbenchMenu open(int id,BlockPos p){var menu=new TrainWorkbenchMenu(id,player.getInventory(),0,level,p);player.containerMenu=menu;return menu;}
        void craft(int id,boolean batch){CraftRecipeC2SPacket.execute(player,new CraftRecipeC2SPacket(id,"ammo_bullet",batch));}
        CompoundTag inventory(){var tag=new CompoundTag();tag.put("Items",player.getInventory().save(new net.minecraft.nbt.ListTag()));return tag;}
        int ammo(){return com.snowyrails.progression.TrainRecipeRegistry.countItem(player.getInventory(),ModItems.AMMO_BULLET.get());}
        public void close(){
            player.containerMenu=player.inventoryMenu;level.removePlayerImmediately(player,net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            for(var b:blocks.entrySet())level.setBlock(b.getKey(),b.getValue(),18);
            level.getDataStorage().set("snowyrails_progression",oldProgress);
        }
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void craftPacketRoundtripIncludesMenuSessionId(GameTestHelper h){
        for(int id:new int[]{0,1,100,127,128,Integer.MAX_VALUE,-1}){
            var packet=new CraftRecipeC2SPacket(id,"ammo_bullet",true);
            var buf=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            try{CraftRecipeC2SPacket.encode(packet,buf);check(packet.equals(CraftRecipeC2SPacket.decode(buf))&&!buf.isReadable(),"craft wire session roundtrip mismatch");}
            finally{buf.release();}
        }pass(h,"craftPacketRoundtripIncludesMenuSessionId");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void delayedCraftFromPreviousMenuCannotSpendInNewMenu(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.open(1,f.pos);f.open(2,f.other);var before=f.inventory();var progress=ProgressionSavedData.get(f.level).save(new CompoundTag());
            f.craft(1,true);
            check(before.equals(f.inventory())&&progress.equals(ProgressionSavedData.get(f.level).save(new CompoundTag())),"previous menu packet crafted in new session");
            f.craft(2,false);check(f.ammo()==8&&f.player.getInventory().getItem(0).getCount()==14,"current menu packet failed exact craft");
        }pass(h,"delayedCraftFromPreviousMenuCannotSpendInNewMenu");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void incorrectCraftMenuIdsCannotSpendOrCreditProgression(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.open(42,f.pos);var before=f.inventory();var progress=ProgressionSavedData.get(f.level).save(new CompoundTag());
            for(int id:new int[]{-1,0,1,41,43,Integer.MAX_VALUE})f.craft(id,true);
            CraftRecipeC2SPacket.execute(f.player,null);
            check(before.equals(f.inventory())&&progress.equals(ProgressionSavedData.get(f.level).save(new CompoundTag())),"mismatched/null packet changed inventory or progress");
        }pass(h,"incorrectCraftMenuIdsCannotSpendOrCreditProgression");
    }
    private static void replacement(GameTestHelper h,boolean tailor){
        try(var f=new Fixture(h)){
            var block=tailor?ModBlocks.TAILOR_STATION.get():ModBlocks.TRAIN_WORKBENCH.get();f.put(f.pos,block.defaultBlockState());
            var menu=f.open(9,f.pos);check(menu.stillValid(f.player),"fixture menu invalid before replacement");var before=f.inventory();
            f.put(f.pos,net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());f.put(f.pos,block.defaultBlockState());
            f.player.containerMenu=menu; // Deliberately retain/reinstall the old reference: invalidation must stick.
            check(!menu.stillValid(f.player),"same-type replacement resurrected old menu");f.craft(9,true);
            check(before.equals(f.inventory()),"replaced anchor accepted old session craft");
            f.open(10,f.pos);f.craft(10,false);check(f.ammo()==8,"fresh replacement menu could not craft");
        }
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void sameTypeWorkbenchReplacementPermanentlyRevokesLiveMenu(GameTestHelper h){replacement(h,false);pass(h,"sameTypeWorkbenchReplacementPermanentlyRevokesLiveMenu");}
    @GameTest(template="empty",timeoutTicks=100)
    public static void sameTypeTailorReplacementPermanentlyRevokesLiveMenu(GameTestHelper h){replacement(h,true);pass(h,"sameTypeTailorReplacementPermanentlyRevokesLiveMenu");}
    @GameTest(template="empty",timeoutTicks=100)
    public static void workbenchPropertyUpdateDoesNotRevokeCurrentSession(GameTestHelper h){
        try(var f=new Fixture(h)){
            var menu=f.open(5,f.pos);f.put(f.pos,f.level.getBlockState(f.pos).setValue(com.snowyrails.block.TrainWorkbenchBlock.FACING,net.minecraft.core.Direction.EAST));
            check(menu.stillValid(f.player),"facing-only update revoked valid anchor");f.craft(5,false);check(f.ammo()==8,"valid facing-updated menu failed craft");
        }pass(h,"workbenchPropertyUpdateDoesNotRevokeCurrentSession");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void closingWorkbenchPermanentlyRevokesRetainedMenuObject(GameTestHelper h){
        try(var f=new Fixture(h)){
            var menu=f.open(6,f.pos);menu.removed(f.player);f.player.containerMenu=menu;
            var before=f.inventory();check(!menu.stillValid(f.player),"removed menu reference revived");f.craft(6,true);
            check(before.equals(f.inventory()),"retained closed menu crafted");
        }pass(h,"closingWorkbenchPermanentlyRevokesRetainedMenuObject");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void removingOtherWorkbenchDoesNotCloseCurrentSession(GameTestHelper h){
        try(var f=new Fixture(h)){
            var menu=f.open(7,f.pos);f.put(f.other,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
            check(f.player.containerMenu==menu&&menu.stillValid(f.player),"unrelated anchor removal closed current menu");f.craft(7,false);check(f.ammo()==8,"unrelated removal broke craft");
        }pass(h,"removingOtherWorkbenchDoesNotCloseCurrentSession");
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void currentSessionBatchCraftKeepsFourCraftLimitAndExactCost(GameTestHelper h){
        try(var f=new Fixture(h)){
            f.open(8,f.pos);f.craft(8,true);
            check(f.ammo()==32&&f.player.getInventory().getItem(0).getCount()==8&&f.player.getInventory().getItem(1).getCount()==4,"session validation changed batch cost/limit");
        }pass(h,"currentSessionBatchCraftKeepsFourCraftLimitAndExactCost");
    }
}
