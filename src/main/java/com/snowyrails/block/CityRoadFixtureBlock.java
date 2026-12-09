package com.snowyrails.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A dimensional traffic sign or unpowered signal head. Variant zero is the
 * old, separately mounted plate: a saved state without the new properties must
 * keep working without creating a post over the player's existing blocks.
 */
public final class CityRoadFixtureBlock extends TrainDecoBlock {
    public static final int LEGACY = 0;
    public static final int WEATHERED = 1;
    public static final int BROKEN = 2;
    public static final int BENT_LEFT = 3;
    public static final int BENT_RIGHT_BROKEN = 4;
    public static final int FALLEN = 5;
    public static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, FALLEN);
    public static final BooleanProperty MIRROR = BooleanProperty.create("mirror");
    private final boolean signal;

    public CityRoadFixtureBlock(boolean signal, Properties properties) {
        super(ShapePreset.WALL_PLAQUE, properties);
        this.signal = signal;
        registerDefaultState(defaultBlockState().setValue(VARIANT, LEGACY).setValue(MIRROR, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(VARIANT, MIRROR);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState below = context.getLevel().getBlockState(context.getClickedPos().below());
        BlockState result = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(VARIANT, WEATHERED);
        if (below.getBlock() instanceof CityRoadPostBlock) {
            int variant = below.getValue(VARIANT);
            result = result.setValue(FACING, below.getValue(FACING))
                    .setValue(VARIANT, variant >= WEATHERED && variant <= BENT_RIGHT_BROKEN ? variant : WEATHERED);
        }
        // While placing a signal, sneaking selects the other side of its arm.
        return result.setValue(MIRROR, signal && context.getPlayer() != null && context.getPlayer().isShiftKeyDown());
    }

    static double offset(int variant) {
        return variant == BENT_LEFT ? -3.5 : variant == BENT_RIGHT_BROKEN ? 3.5 : 0;
    }

    /** Match the clockwise rotations used by Minecraft's blockstate models. */
    static VoxelShape rotateBox(Direction facing, double x1, double y1, double z1,
                                double x2, double y2, double z2) {
        return switch (facing) {
            case EAST -> Block.box(16 - z2, y1, x1, 16 - z1, y2, x2);
            case SOUTH -> Block.box(16 - x2, y1, 16 - z2, 16 - x1, y2, 16 - z1);
            case WEST -> Block.box(z1, y1, 16 - x2, z2, y2, 16 - x1);
            default -> Block.box(x1, y1, z1, x2, y2, z2);
        };
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        int variant = state.getValue(VARIANT);
        if (variant == LEGACY) return rotateBox(facing, 1, 1, 14.5, 15, 15, 16);
        if (signal && variant == FALLEN)
            return rotateBox(facing, -14, 0, 2, 30, 6, 14);
        double center = 8 + offset(variant);
        if (signal) {
            boolean mirror = state.getValue(MIRROR);
            double x1 = mirror ? center - 2 : center - 18.5;
            double x2 = mirror ? center + (variant == BROKEN || variant == BENT_RIGHT_BROKEN ? 20 : 18.5) : center + 2;
            return rotateBox(facing, x1, -13, 2.7, x2, 16, 12);
        }
        // The head is an overhead sheet, not an invisible full-block cube.
        // A bent sheet extends a little above and below its origin block.
        boolean bent = variant == BENT_LEFT || variant == BENT_RIGHT_BROKEN;
        double halfWidth = bent ? 9.2 : 7;
        return rotateBox(facing, center - halfWidth, bent ? -1 : 0, 5.3,
                center + halfWidth, bent ? 18 : 16, 10);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        // Upright sheets and overhead traffic heads do not obstruct the pavement;
        // the independently modelled posts are solid. Fallen signals remain tangible.
        return signal && state.getValue(VARIANT) == FALLEN ? getShape(state, level, pos, context) : Shapes.empty();
    }
}
