package com.snowyrails.block;

import com.snowyrails.blockentity.TrainTvBlockEntity;
import com.snowyrails.client.audio.ClientTvManager;
import com.snowyrails.train.ServerTvManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;

/**
 * Wall-mounted Soviet dining-car television "ЭЛЕКТРОНИКА 402".
 * <ul>
 *   <li>RMB: switch on / next channel (files from {@code config/snowyrails/tv/}), then off.</li>
 *   <li>Shift + RMB: immediate power off.</li>
 *   <li>Mouse wheel while aiming: volume 10%..100%, exactly like the "ВЭФ" radio.</li>
 * </ul>
 * The picture itself is drawn by {@code TrainTvRenderer}; the tube, knobs and speaker
 * grille live in the {@code train_tv} model. {@code FACING} and {@code LIT=false} are the
 * defaults, so the state stays compatible with saves created before the TV existed.
 */
public class TrainTvBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    // 14 x 15 x 9 block-pixel cabinet, mounted flush against the wall behind FACING.
    private static final VoxelShape SHAPE_NORTH = Block.box(1.0, 0.0, 4.0, 15.0, 15.0, 13.0);
    private static final VoxelShape SHAPE_SOUTH = Block.box(1.0, 0.0, 3.0, 15.0, 15.0, 12.0);
    private static final VoxelShape SHAPE_EAST = Block.box(3.0, 0.0, 1.0, 12.0, 15.0, 15.0);
    private static final VoxelShape SHAPE_WEST = Block.box(4.0, 0.0, 1.0, 13.0, 15.0, 15.0);

    public TrainTvBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(LIT, false);
    }

    private static VoxelShape shapeFor(BlockState state) {
        return switch (state.getValue(FACING)) {
            case EAST -> SHAPE_EAST;
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            default -> SHAPE_NORTH;
        };
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeFor(state);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapeFor(state);
    }

    /**
     * The cabinet is a real model (wood, knobs, grille); the renderer only adds the
     * convex tube on top of it, so a shader-less client still sees a complete TV.
     */
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TrainTvBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        // Client-only ticker: it advances the glitch timer and honours the synced LIT state.
        if (!level.isClientSide || type != com.snowyrails.registry.ModBlockEntities.TRAIN_TV.get()) {
            return null;
        }
        return (tickLevel, tickPos, tickState, entity) -> {
            if (entity instanceof TrainTvBlockEntity tv) {
                TrainTvBlockEntity.clientTick(tickLevel, tickPos, tickState, tv);
            }
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            // The client decides between on / next channel / off and notifies the server,
            // exactly like TrainRadioBlock and ClientRadioManager do.
            boolean turnOff = player.isShiftKeyDown();
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientTvManager.onTvInteract(pos, turnOff));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            if (level instanceof ServerLevel serverLevel) {
                ServerTvManager.stopTv(serverLevel, pos);
            } else if (level.isClientSide) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientTvManager.stopLocal(pos));
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
