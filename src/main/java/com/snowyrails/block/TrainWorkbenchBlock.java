package com.snowyrails.block;

import com.snowyrails.menu.TrainWorkbenchMenu;
import com.snowyrails.network.ModNetwork;
import com.snowyrails.network.SyncProgressionS2CPacket;
import com.snowyrails.progression.ProgressionSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

public class TrainWorkbenchBlock extends HorizontalDirectionalBlock {
    private static final Component TITLE = Component.translatable("container.snowyrails.train_workbench");

    public TrainWorkbenchBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving){
        if(!state.is(next.getBlock())&&level instanceof net.minecraft.server.level.ServerLevel server)
            com.snowyrails.menu.TrainWorkbenchMenu.closeForRemovedBlock(server,pos);
        super.onRemove(state,level,pos,next,moving);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer sp) {
            openWorkbench(sp, pos, 0, TITLE);
        }
        return InteractionResult.CONSUME;
    }

    public static void openWorkbench(ServerPlayer player, BlockPos pos, int initialTab, Component title) {
        if (!player.isAlive() || player.isRemoved() || player.isSpectator()
                || com.snowyrails.cold.PlayerActionState.isIncapacitated(player)
                || !com.snowyrails.train.ShipInteractionReach.canReach(player, player.serverLevel(), pos, .5, 64.0)) return;
        Block block = player.serverLevel().getBlockState(pos).getBlock();
        if (!(block instanceof TrainWorkbenchBlock) && !(block instanceof TailorStationBlock)) return;
        ServerLevel overworld = player.server.getLevel(Level.OVERWORLD);
        if (overworld != null) {
            ModNetwork.sendToPlayer(player, SyncProgressionS2CPacket.from(ProgressionSavedData.get(overworld)));
        }
        MenuProvider provider = new SimpleMenuProvider(
                (containerId, inv, p) -> new TrainWorkbenchMenu(containerId, inv, initialTab, player.serverLevel(), pos),
                title
        );
        NetworkHooks.openScreen(player, provider, buf -> buf.writeByte(initialTab));
        if(block instanceof TrainWorkbenchBlock&&player.containerMenu instanceof TrainWorkbenchMenu)
            com.snowyrails.world.WorkbenchOnboarding.opened(player);
    }
}
