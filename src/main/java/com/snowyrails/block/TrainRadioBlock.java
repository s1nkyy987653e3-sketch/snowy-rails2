package com.snowyrails.block;

import com.snowyrails.client.audio.ClientRadioManager;
import com.snowyrails.train.ServerRadioManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * Cozy vintage Soviet tube radio ("ВЭФ").
 * <ul>
 *   <li>RMB: turn on / switch to next station (custom tracks from config/snowyrails/radio/ first,
 *       followed by 3 original warm winter radio loops, then off).</li>
 *   <li>Shift + RMB: immediately turn off.</li>
 *   <li>Mouse wheel while aiming: smoothly adjust volume (10%..100%).</li>
 * </ul>
 * Keeps {@code FACING} and defaults {@code LIT=false} for seamless compatibility with earlier saves.
 */
public class TrainRadioBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private static final VoxelShape SHAPE_NORTH = Block.box(2.0, 0.0, 4.5, 14.0, 10.0, 12.0);
    private static final VoxelShape SHAPE_EAST = Block.box(4.0, 0.0, 2.0, 11.5, 10.0, 14.0);
    private static final VoxelShape SHAPE_SOUTH = Block.box(2.0, 0.0, 4.0, 14.0, 10.0, 11.5);
    private static final VoxelShape SHAPE_WEST = Block.box(4.5, 0.0, 2.0, 12.0, 10.0, 14.0);

    public TrainRadioBlock(Properties properties) {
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

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            boolean turnOff = player.isShiftKeyDown();
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientRadioManager.onRadioInteract(pos, turnOff));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            if (level instanceof ServerLevel serverLevel) {
                ServerRadioManager.stopRadio(serverLevel, pos);
            } else if (level.isClientSide) {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientRadioManager.stopLocal(pos));
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LIT) && random.nextInt(12) == 0) {
            // Warm cozy floating musical note drifting gently upward from the wooden grille
            double colorHue = (random.nextInt(4) * 2.0 + 3.0) / 24.0;
            com.snowyrails.client.ShipAttachedParticles.add(level,pos,
                    ParticleTypes.NOTE,
                    pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.36,
                    pos.getY() + 0.72 + random.nextDouble() * 0.12,
                    pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.36,
                    colorHue, 0.0, 0.0
            );
        }
    }
}
