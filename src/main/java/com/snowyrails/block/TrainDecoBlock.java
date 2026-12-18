package com.snowyrails.block;

import com.snowyrails.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Reusable directional structural & decorative block for the Russian-winter train.
 * Provides accurate horizontally-rotated VoxelShapes, optional ambient particles
 * (samovar steam, stove embers), and optional interactive RMB flavor feedback.
 */
public class TrainDecoBlock extends HorizontalDirectionalBlock {
    public enum ShapePreset {
        FULL(0, 0, 0, 16, 16, 16, true),
        LOW_SLAB(0, 0, 0, 16, 8, 16, true),
        TOP_SLAB(0, 8, 0, 16, 16, 16, true),
        CARPET_THIN(0, 0, 0, 16, 1, 16, false),
        WINDOW(0, 0, 6.5, 16, 16, 9.5, true),
        // Wall-mounted plaques sit on the SOUTH (+Z) edge when FACING=NORTH (facing out toward -Z)
        WALL_PLAQUE(1, 3, 14.5, 15, 13, 16, false),
        WALL_POSTER(1, 1, 15.0, 15, 15, 16, false),
        CEILING_FIXTURE(1, 13, 4, 15, 16, 12, false),
        CASH_REGISTER(2, 0, 3, 14, 10, 13, true),
        SCHOOL_DESK(0, 0, 1, 16, 13, 15, true),
        PICKUP_TERMINAL(2, 0, 4, 14, 15, 12, true),
        PARCEL(1, 0, 1, 15, 12, 15, true),
        FIRST_AID_KIT(2, 0, 4, 14, 10, 12, true),
        STOP_KRAN(4, 2, 12.0, 12, 14, 16, false),
        EXIT_SIGN(2, 9, 13.5, 14, 15, 16, false),
        CLOCK(3, 3, 13.5, 13, 13, 16, false),
        COAT_RACK(1, 3, 12.5, 15, 15, 16, false),
        TOOL_RACK(1, 1, 14.0, 15, 15, 16, false),
        LUGGAGE_RACK(0, 4, 6.0, 16, 15, 16, true),
        RADIATOR(1, 0, 11.5, 15, 11, 16, true),
        // Exterior machinery & fittings
        WHEEL(0, 0, 2, 16, 16, 14, true),
        COUPLER(2, 3, 0, 14, 13, 16, true),
        SNOWPLOW(0, 0, 0, 16, 12, 16, true),
        SMOKESTACK(2, 0, 2, 14, 16, 14, true),
        WHISTLE(4, 0, 4, 12, 14, 12, true),
        VENT(3, 0, 3, 13, 9, 13, true),
        RAILING(0, 0, 6.5, 16, 16, 9.5, true),
        RAILING_CORNER(5, 0, 5, 16, 16, 16, true),
        ICICLES(0, 7, 12, 16, 16, 16, false),
        TAILLIGHT(4, 0, 4, 12, 11, 12, true),
        // Cozy interior props
        SAMOVAR(4, 0, 4, 12, 14, 12, true),
        CUP(5.5, 0, 5.5, 10.5, 7.5, 10.5, false),
        BREAD_PLATE(2.5, 0, 3.0, 13.5, 4.5, 13.0, false),
        RADIO(2.0, 0, 4.5, 14.0, 10.0, 12.0, true),
        PLANT(4.5, 0, 4.5, 11.5, 13.0, 11.5, false),
        PARTITION_POST(4, 0, 4, 12, 16, 12, true),
        PARTITION_TOP(0, 10, 4, 16, 16, 12, true),
        VICE(1.5, 0, 2.5, 14.5, 13.0, 13.5, true),
        TOOLBOX(2.0, 0, 4.0, 14.0, 8.5, 12.0, true),
        COAL_PILE(0, 0, 0, 16, 12, 16, true);

        final VoxelShape north;
        final VoxelShape east;
        final VoxelShape south;
        final VoxelShape west;
        final boolean solidCollision;

        ShapePreset(double x1, double y1, double z1, double x2, double y2, double z2, boolean solidCollision) {
            this.solidCollision = solidCollision;
            this.north = Block.box(x1, y1, z1, x2, y2, z2);
            // Match Minecraft blockstate y-rotation (clockwise when viewed from above):
            // (x, z) -> (16 - z, x) for y=90 (east)
            this.east = Block.box(16.0 - z2, y1, x1, 16.0 - z1, y2, x2);
            this.south = Block.box(16.0 - x2, y1, 16.0 - z2, 16.0 - x1, y2, 16.0 - z1);
            this.west = Block.box(z1, y1, 16.0 - x2, z2, y2, 16.0 - x1);
        }

        VoxelShape forDirection(Direction dir) {
            return switch (dir) {
                case EAST -> east;
                case SOUTH -> south;
                case WEST -> west;
                default -> north;
            };
        }
    }

    public enum InteractionKind {
        NONE,
        STOP_KRAN,
        SAMOVAR,
        RADIO,
        PODSTAKANNIK
    }

    public enum ParticleKind {
        NONE,
        STEAM,
        STOVE_EMBER,
        FORGE_EMBER
    }

    private final ShapePreset shapePreset;
    private final InteractionKind interactionKind;
    private final ParticleKind particleKind;

    public TrainDecoBlock(ShapePreset shapePreset, Properties properties) {
        this(shapePreset, InteractionKind.NONE, ParticleKind.NONE, properties);
    }

    public TrainDecoBlock(ShapePreset shapePreset, InteractionKind interactionKind, ParticleKind particleKind, Properties properties) {
        super(properties);
        this.shapePreset = shapePreset;
        this.interactionKind = interactionKind;
        this.particleKind = particleKind;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapePreset.forDirection(state.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapePreset.solidCollision ? shapePreset.forDirection(state.getValue(FACING)) : Shapes.empty();
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (interactionKind == InteractionKind.NONE || hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            switch (interactionKind) {
                case STOP_KRAN -> {
                    level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.5F, 1.35F);
                    player.displayClientMessage(
                            Component.translatable("message.snowyrails.deco.stop_kran").withStyle(ChatFormatting.RED),
                            true
                    );
                }
                case SAMOVAR -> {
                    level.playSound(null, pos, ModSounds.SAMOVAR_POUR.get(), SoundSource.BLOCKS, 0.65F, 0.96F + level.random.nextFloat() * 0.08F);
                    player.displayClientMessage(
                            Component.translatable("message.snowyrails.deco.samovar").withStyle(ChatFormatting.GOLD),
                            true
                    );
                }
                case RADIO -> {
                    level.playSound(null, pos, ModSounds.RADIO_STATIC.get(), SoundSource.BLOCKS, 0.58F, 0.94F + level.random.nextFloat() * 0.12F);
                    int idx = level.random.nextInt(3);
                    player.displayClientMessage(
                            Component.translatable("message.snowyrails.deco.radio." + idx).withStyle(ChatFormatting.AQUA),
                            true
                    );
                }
                case PODSTAKANNIK -> {
                    level.playSound(null, pos, SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.45F, 1.15F);
                    player.displayClientMessage(
                            Component.translatable("message.snowyrails.deco.tea").withStyle(ChatFormatting.YELLOW),
                            true
                    );
                }
                default -> {
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        switch (particleKind) {
            case STEAM -> {
                if (random.nextInt(4) == 0) {
                    com.snowyrails.client.ShipAttachedParticles.add(level,pos,
                            ParticleTypes.CLOUD,
                            pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.08,
                            pos.getY() + 0.92,
                            pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.08,
                            0.0, 0.015, 0.0
                    );
                }
            }
            case STOVE_EMBER -> {
                if (random.nextInt(5) == 0) {
                    Direction d = state.getValue(FACING);
                    com.snowyrails.client.ShipAttachedParticles.add(level,pos,
                            ParticleTypes.FLAME,
                            pos.getX() + 0.5 + d.getStepX() * 0.52 + (random.nextDouble() - 0.5) * 0.2,
                            pos.getY() + 0.35 + random.nextDouble() * 0.12,
                            pos.getZ() + 0.5 + d.getStepZ() * 0.52 + (random.nextDouble() - 0.5) * 0.2,
                            0.0, 0.005, 0.0
                    );
                }
                if (random.nextInt(9) == 0) {
                    com.snowyrails.client.ShipAttachedParticles.add(level,pos,
                            ParticleTypes.CLOUD,
                            pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5,
                            0.0, 0.016, 0.0
                    );
                }
                if (random.nextInt(45) == 0) {
                    level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                            SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.35F, 0.95F, false);
                }
            }
            case FORGE_EMBER -> {
                if (random.nextInt(4) == 0) {
                    Direction d = state.getValue(FACING);
                    com.snowyrails.client.ShipAttachedParticles.add(level,pos,
                            ParticleTypes.LAVA,
                            pos.getX() + 0.5 + d.getStepX() * 0.52,
                            pos.getY() + 0.42,
                            pos.getZ() + 0.5 + d.getStepZ() * 0.52,
                            0.0, 0.01, 0.0
                    );
                }
                if (random.nextInt(40) == 0) {
                    level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                            SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.32F, 0.9F, false);
                }
            }
            default -> {
            }
        }
    }
}
