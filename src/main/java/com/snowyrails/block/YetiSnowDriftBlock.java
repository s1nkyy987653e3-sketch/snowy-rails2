package com.snowyrails.block;

import com.snowyrails.SnowyRailsMod;
import com.snowyrails.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The packed snow wall that the yeti drags across the line between stations 3 and 4.
 *
 * <p>It is deliberately not a plain snow block: it reads as a wind-packed drift with ice lenses,
 * emits drifting snow when the boss is alive, and disappears with a loud crack when the yield is
 * removed. The whole wall only occupies the track corridor, never the station or the surrounding
 * buildings.</p>
 */
public class YetiSnowDriftBlock extends Block {

    /** 0..3 wind-carved variants, purely cosmetic. */
    public static final IntegerProperty SHAPE = IntegerProperty.create("shape", 0, 3);
    /** Thickness: 0..2 layers of packed snow in front of the wall. */
    public static final IntegerProperty THICKNESS = IntegerProperty.create("thickness", 0, 2);

    private static final VoxelShape CORE = Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 16.0);
    private static final VoxelShape THIN = Block.box(0.0, 0.0, 0.0, 16.0, 11.0, 16.0);

    public YetiSnowDriftBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(SHAPE, 0).setValue(THICKNESS, 1));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SHAPE, THICKNESS);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(THICKNESS) == 0 ? THIN : CORE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(THICKNESS) == 0 ? THIN : CORE;
    }

    @Override
    public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
        return false;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(9) != 0) {
            return;
        }
        double x = pos.getX() + random.nextDouble();
        double y = pos.getY() + 0.6 + random.nextDouble() * 0.4;
        double z = pos.getZ() + random.nextDouble();
        level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, 0.0, -0.02, 0.0);
        if (random.nextInt(14) == 0) {
            level.addParticle(ParticleTypes.POOF, x, y, z, 0.0, 0.01, 0.0);
        }
    }

    /** Loud, readable collapse used when the boss dies and the road opens. */
    public static void collapse(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                8, 0.6, 0.8, 0.6, 0.06);
        if (level.random.nextInt(6) == 0) {
            level.playSound(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.SNOW_BREAK, SoundSource.BLOCKS, 0.9F, 0.7F + level.random.nextFloat() * 0.3F);
        }
    }

    public static boolean isDrift(BlockState state) {
        return state.is(ModBlocks.YETI_SNOW_DRIFT.get());
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !oldState.is(this) && level.random.nextInt(4) == 0) {
            SnowyRailsMod.LOGGER.debug("Yeti drift placed at {}", pos);
        }
    }
}
