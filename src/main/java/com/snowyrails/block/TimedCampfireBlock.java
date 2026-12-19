package com.snowyrails.block;

import com.snowyrails.blockentity.TimedCampfireBlockEntity;
import com.snowyrails.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Abandoned station & POI campfire that starts extinguished (burn_stage=0, lit=false).
 * Players can ignite it with RMB (works bare-handed with pocket matches or with flint & steel).
 * Burns brightly for 30 seconds (600 ticks), then slowly dies down:
 * - Stage 3 (30..10s left): roaring flame, light 14
 * - Stage 2 (10..4s left):  dimming flame, light 9
 * - Stage 1 (4..0s left):   glowing dying embers, light 5
 * - Stage 0 (0s):           cold ash, light 0; once exhausted it cannot be re-lit
 * A newly generated, unlit campfire can be lit once, and embers can still be stoked
 * before the countdown reaches zero. Exhaustion is saved in the block state.
 */
public class TimedCampfireBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty EXHAUSTED = BooleanProperty.create("exhausted");
    public static final IntegerProperty BURN_STAGE = IntegerProperty.create("burn_stage", 0, 3);

    public static final int TOTAL_BURN_TICKS = 30 * 20; // 30 seconds = 600 ticks
    public static final int LOW_FLAME_THRESHOLD = 10 * 20;
    public static final int EMBER_THRESHOLD = 4 * 20;

    protected static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 7.0, 16.0);

    public TimedCampfireBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(LIT, false)
                .setValue(EXHAUSTED, false)
                .setValue(BURN_STAGE, 0));
    }

    public static int lightLevelFor(BlockState state) {
        return switch (state.getValue(BURN_STAGE)) {
            case 3 -> 14;
            case 2 -> 9;
            case 1 -> 5;
            default -> 0;
        };
    }

    public static int stageForTicks(int ticks) {
        if (ticks <= 0) {
            return 0;
        }
        if (ticks <= EMBER_THRESHOLD) {
            return 1;
        }
        if (ticks <= LOW_FLAME_THRESHOLD) {
            return 2;
        }
        return 3;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, EXHAUSTED, BURN_STAGE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState()
                .setValue(FACING, ctx.getHorizontalDirection())
                .setValue(LIT, false)
                .setValue(BURN_STAGE, 0);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        int curStage = state.getValue(BURN_STAGE);
        // Consume the interaction so flint and steel or a fire charge cannot bypass the
        // spent state. Only a fresh fire or still-glowing embers may be stoked.
        if (state.getValue(EXHAUSTED)) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (curStage >= 3) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            BlockEntity be = level.getBlockEntity(pos);
            if (!(be instanceof TimedCampfireBlockEntity campfire) || !campfire.ignite(TOTAL_BURN_TICKS)) {
                return InteractionResult.CONSUME;
            }
            ItemStack held = player.getItemInHand(hand);
            if (held.getItem() instanceof FlintAndSteelItem && !player.getAbilities().instabuild) {
                held.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            }
            level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 0.85F, 0.92F + level.random.nextFloat() * 0.16F);
            level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.32F, 1.15F);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        } else {
            RandomSource r = level.random;
            for (int i = 0; i < 6; i++) {
                level.addParticle(ParticleTypes.FLAME,
                        pos.getX() + 0.3 + r.nextDouble() * 0.4,
                        pos.getY() + 0.32 + r.nextDouble() * 0.2,
                        pos.getZ() + 0.3 + r.nextDouble() * 0.4,
                        0.0, 0.03 + r.nextDouble() * 0.02, 0.0);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void animateTick(BlockState state,Level level,BlockPos pos,RandomSource random){
        if(!state.getValue(LIT)&&!state.getValue(EXHAUSTED)&&random.nextInt(10)==0)
            com.snowyrails.client.ShipAttachedParticles.add(level,pos,com.snowyrails.registry.ModWeaponParticles.CAMP_MARKER.get(),
                    pos.getX()+.5,pos.getY()+.45,pos.getZ()+.5,0,0,0);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (state.getValue(BURN_STAGE) >= 2 && entity instanceof LivingEntity living && !EnchantmentHelper.hasFrostWalker(living)) {
            entity.hurt(level.damageSources().inFire(), 1.0F);
        }
        super.entityInside(state, level, pos, entity);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rng) {
        int stage = state.getValue(BURN_STAGE);
        if (stage <= 0) {
            return;
        }
        if (stage >= 2 && rng.nextInt(stage == 3 ? 8 : 16) == 0) {
            level.playLocalSound(
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS,
                    (stage == 3 ? 0.55F : 0.28F) + rng.nextFloat() * 0.25F,
                    0.75F + rng.nextFloat() * 0.4F,
                    false
            );
        }

        double cx = pos.getX() + 0.5;
        double cy = pos.getY() + 0.42;
        double cz = pos.getZ() + 0.5;

        if (stage == 3) {
            if (rng.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        cx + (rng.nextDouble() - 0.5) * 0.35, cy + 0.25, cz + (rng.nextDouble() - 0.5) * 0.35,
                        0.0, 0.048, 0.0);
            }
            if (rng.nextInt(4) == 0) {
                level.addParticle(ParticleTypes.LAVA, cx, cy, cz,
                        (rng.nextFloat() - 0.5F) * 0.04F, 0.04F, (rng.nextFloat() - 0.5F) * 0.04F);
            }
        } else if (stage == 2) {
            if (rng.nextInt(2) == 0) {
                level.addParticle(ParticleTypes.SMOKE,
                        cx + (rng.nextDouble() - 0.5) * 0.32, cy + 0.12, cz + (rng.nextDouble() - 0.5) * 0.32,
                        0.0, 0.032, 0.0);
            }
            if (rng.nextInt(4) == 0) {
                level.addParticle(ParticleTypes.FLAME,
                        cx + (rng.nextDouble() - 0.5) * 0.25, cy - 0.05, cz + (rng.nextDouble() - 0.5) * 0.25,
                        0.0, 0.015, 0.0);
            }
        } else {
            // Dying glowing embers: wisps of grey smoke and faint rising sparks
            if (rng.nextInt(2) == 0) {
                level.addParticle(ParticleTypes.SMOKE,
                        cx + (rng.nextDouble() - 0.5) * 0.35, cy, cz + (rng.nextDouble() - 0.5) * 0.35,
                        0.0, 0.025, 0.0);
            }
            if (rng.nextInt(6) == 0) {
                level.addParticle(ParticleTypes.SMALL_FLAME,
                        cx + (rng.nextDouble() - 0.5) * 0.25, cy - 0.14, cz + (rng.nextDouble() - 0.5) * 0.25,
                        0.0, 0.01, 0.0);
            }
        }
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TimedCampfireBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide
                ? createTickerHelper(type, ModBlockEntities.STATION_CAMPFIRE.get(), TimedCampfireBlockEntity::clientTick)
                : createTickerHelper(type, ModBlockEntities.STATION_CAMPFIRE.get(), TimedCampfireBlockEntity::serverTick);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
