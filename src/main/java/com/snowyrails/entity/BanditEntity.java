package com.snowyrails.entity;

import com.snowyrails.cold.PlayerColdData;
import com.snowyrails.cold.PlayerColdProvider;
import com.snowyrails.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Hostile masked winter bandit patrolling abandoned Soviet panel stations and trackside POIs.
 * Carries makeshift melee weapons (crowbar, fire axe, ice pick), patrols around its spawn anchor,
 * attacks approaching players (sparing knocked-down teammates so co-op revives stay fair),
 * and drops survival supplies plus zone-tier crafting loot on defeat.
 */
public class BanditEntity extends Monster {
    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(BanditEntity.class, EntityDataSerializers.INT);

    private int zoneTier = 1;
    @Nullable
    private BlockPos homePos;
    private int patrolRadius = 15;

    public BanditEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 8;
        if (this.getNavigation() instanceof GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
            nav.setCanPassDoors(true);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.15);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_VARIANT, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.18, true));
        this.goalSelector.addGoal(3, new PatrolHomeGoal(this, 0.72));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers(BanditEntity.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this,
                Player.class,
                4,
                true,
                false,
                target -> target instanceof Player p && isValidBanditTarget(p)
        ));
    }

    private static boolean isValidBanditTarget(Player player) {
        if (player.isCreative() || player.isSpectator() || !player.isAlive()) {
            return false;
        }
        return !player.getCapability(PlayerColdProvider.PLAYER_COLD)
                .map(PlayerColdData::isKnockedDown)
                .orElse(false);
    }

    public int getVariant() {
        return this.entityData.get(DATA_VARIANT) & 1;
    }

    public void setVariant(int variant) {
        this.entityData.set(DATA_VARIANT, variant & 1);
    }

    public int getZoneTier() {
        return zoneTier;
    }

    public void configureForStation(BlockPos home, int radius, int tier, RandomSource rng) {
        this.homePos = home.immutable();
        this.patrolRadius = Mth.clamp(radius, 6, 36);
        this.zoneTier = Mth.clamp(tier, 1, 4);
        this.setVariant(rng.nextInt(2));
        this.setPersistenceRequired();
        applyTierStats();
        equipTierWeapon(rng);
    }

    private void applyTierStats() {
        double hp = switch (zoneTier) {
            case 2 -> 30.0;
            case 3 -> 36.0;
            case 4 -> 42.0;
            default -> 24.0;
        };
        double dmg = switch (zoneTier) {
            case 2 -> 5.0;
            case 3 -> 6.0;
            case 4 -> 7.0;
            default -> 4.0;
        };
        double spd = switch (zoneTier) {
            case 2 -> 0.28;
            case 3 -> 0.29;
            case 4 -> 0.30;
            default -> 0.27;
        };
        double armor = (zoneTier - 1) * 2.0 + 2.0;

        AttributeInstance maxHp = getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null) {
            maxHp.setBaseValue(hp);
            setHealth((float) hp);
        }
        AttributeInstance atk = getAttribute(Attributes.ATTACK_DAMAGE);
        if (atk != null) {
            atk.setBaseValue(dmg);
        }
        AttributeInstance mov = getAttribute(Attributes.MOVEMENT_SPEED);
        if (mov != null) {
            mov.setBaseValue(spd);
        }
        AttributeInstance arm = getAttribute(Attributes.ARMOR);
        if (arm != null) {
            arm.setBaseValue(armor);
        }
        this.xpReward = 7 + zoneTier * 3;
    }

    private void equipTierWeapon(RandomSource rng) {
        Item weapon = switch (zoneTier) {
            case 1 -> rng.nextFloat() < 0.72F ? ModItems.CROWBAR.get() : ModItems.FIRE_AXE.get();
            case 2 -> rng.nextFloat() < 0.45F ? ModItems.CROWBAR.get() : ModItems.FIRE_AXE.get();
            case 3 -> rng.nextFloat() < 0.55F ? ModItems.FIRE_AXE.get() : ModItems.ICE_PICK.get();
            default -> rng.nextFloat() < 0.35F ? ModItems.FIRE_AXE.get() : ModItems.ICE_PICK.get();
        };
        this.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(weapon));
        // Small rare chance to drop their weapon (normal crafting loot always comes from dropCustomDeathLoot + loot table)
        this.setDropChance(EquipmentSlot.MAINHAND, 0.08F);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData spawnData,
                                        @Nullable CompoundTag tag) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, spawnData, tag);
        if (this.homePos == null) {
            this.homePos = this.blockPosition();
        }
        if (this.getMainHandItem().isEmpty()) {
            this.setVariant(level.getRandom().nextInt(2));
            applyTierStats();
            equipTierWeapon(level.getRandom());
        }
        return data;
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (!recentlyHit) {
            return;
        }
        // Guaranteed tier-relevant winter crafting loot on defeat so fighting bandits pays off!
        int rolls = 1 + (this.random.nextFloat() < 0.55F + looting * 0.15F ? 1 : 0);
        for (int i = 0; i < rolls; i++) {
            Item res = pickTierResource(this.zoneTier, this.random);
            int cnt = 1 + (this.random.nextFloat() < 0.4F ? 1 : 0);
            this.spawnAtLocation(new ItemStack(res, cnt));
        }
        if (this.zoneTier >= 3 && this.random.nextFloat() < 0.25F) {
            this.spawnAtLocation(new ItemStack(ModItems.ARMY_MEDKIT.get(), 1));
        }
    }

    private static Item pickTierResource(int tier, RandomSource rng) {
        int r = rng.nextInt(3);
        return switch (tier) {
            case 2 -> switch (r) {
                case 0 -> ModItems.THERMAL_LINING.get();
                case 1 -> ModItems.REINFORCED_CLOTH.get();
                default -> ModItems.COPPER_WIRING.get();
            };
            case 3, 4 -> switch (r) {
                case 0 -> ModItems.POLAR_MEMBRANE.get();
                case 1 -> ModItems.HEATING_COIL.get();
                default -> ModItems.CRYO_ALLOY.get();
            };
            default -> switch (r) {
                case 0 -> ModItems.WOLF_PELT.get();
                case 1 -> ModItems.THICK_FABRIC.get();
                default -> ModItems.SCRAP_METAL.get();
            };
        };
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", getVariant());
        tag.putInt("ZoneTier", zoneTier);
        tag.putInt("PatrolRadius", patrolRadius);
        if (homePos != null) {
            tag.putInt("HomeX", homePos.getX());
            tag.putInt("HomeY", homePos.getY());
            tag.putInt("HomeZ", homePos.getZ());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(tag.getInt("Variant"));
        zoneTier = Mth.clamp(tag.contains("ZoneTier") ? tag.getInt("ZoneTier") : 1, 1, 4);
        patrolRadius = Mth.clamp(tag.contains("PatrolRadius") ? tag.getInt("PatrolRadius") : 15, 6, 36);
        if (tag.contains("HomeX")) {
            homePos = new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ"));
        }
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null; // Silent masked raiders — footsteps in snow feel far more tense and realistic than zombie groans
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PLAYER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.22F, 0.92F + random.nextFloat() * 0.14F);
    }

    @Override
    public float getVoicePitch() {
        return 0.78F + (this.getVariant() * 0.08F) + (this.random.nextFloat() - 0.5F) * 0.08F;
    }

    /**
     * Calm patrol loop keeping bandits walking naturally around their station platform, rooms, and POI yards.
     */
    private static final class PatrolHomeGoal extends Goal {
        private final BanditEntity mob;
        private final double speed;
        private double targetX;
        private double targetY;
        private double targetZ;
        private int cooldownTicks = 0;

        PatrolHomeGoal(BanditEntity mob, double speed) {
            this.mob = mob;
            this.speed = speed;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.getTarget() != null) {
                return false;
            }
            if (cooldownTicks > 0) {
                cooldownTicks--;
                return false;
            }
            BlockPos home = mob.homePos != null ? mob.homePos : mob.blockPosition();
            double distSqr = mob.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);

            Vec3 dest;
            if (distSqr > (double) (mob.patrolRadius * mob.patrolRadius)) {
                dest = DefaultRandomPos.getPosTowards(mob, 12, 4, Vec3.atBottomCenterOf(home), Math.PI / 2.0);
            } else {
                dest = DefaultRandomPos.getPos(mob, Math.min(10, mob.patrolRadius), 4);
                if (dest != null && dest.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5)
                        > (double) ((mob.patrolRadius + 3) * (mob.patrolRadius + 3))) {
                    dest = null;
                }
            }
            if (dest == null) {
                cooldownTicks = 30;
                return false;
            }
            targetX = dest.x;
            targetY = dest.y;
            targetZ = dest.z;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return mob.getTarget() == null && !mob.getNavigation().isDone();
        }

        @Override
        public void start() {
            mob.getNavigation().moveTo(targetX, targetY, targetZ, speed);
        }

        @Override
        public void stop() {
            cooldownTicks = 45 + mob.getRandom().nextInt(70);
        }
    }
}
