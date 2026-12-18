package com.snowyrails.entity;

import com.snowyrails.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Ordinary peaceful winter survivor living inside intact warm houses scattered across the snowy plains
 * and inside the Station 4 "Depot" safe hub (where specialist traders also offer barter trades).
 * Survivors never attack players, let travelers warm up indoors, and drop zero loot or XP.
 */
public class SurvivorEntity extends PathfinderMob implements Merchant {
    public static final int VARIANT_COUNT = 3;
    private static final int HOUSE_DIALOGUE_COUNT = 5;
    private static final int DEPOT_DIALOGUE_COUNT = 4;

    public static final int ROLE_HOUSE_RESIDENT = 0;
    public static final int ROLE_DEPOT_RESIDENT = 1;
    public static final int ROLE_TRADER_FUEL = 2;
    public static final int ROLE_TRADER_MEDIC = 3;
    public static final int ROLE_TRADER_GEAR = 4;
    public static final int ROLE_STATION_TRADER = 5;

    private static final EntityDataAccessor<Boolean> DATA_VASYA =
            SynchedEntityData.defineId(SurvivorEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(SurvivorEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ROLE =
            SynchedEntityData.defineId(SurvivorEntity.class, EntityDataSerializers.INT);

    @Nullable
    private BlockPos homePos;
    private int homeRadius = 4;
    private long lastTalkTick = -200L;

    @Nullable
    private Player tradingPlayer;
    @Nullable
    private Player removingMenuCustomer;
    @Nullable
    private MerchantOffers offers;
    private long lastRestockTick = 0L;

    public SurvivorEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        if (this.getNavigation() instanceof GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
            nav.setCanPassDoors(true);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.21)
                .add(Attributes.FOLLOW_RANGE, 12.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_VASYA, false);
        this.entityData.define(DATA_VARIANT, 0);
        this.entityData.define(DATA_ROLE, ROLE_HOUSE_RESIDENT);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(2, new StayInWarmHomeGoal(this, 0.55));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    public int getVariant() {
        return Math.floorMod(this.entityData.get(DATA_VARIANT), VARIANT_COUNT);
    }

    public void setVariant(int variant) {
        this.entityData.set(DATA_VARIANT, Math.floorMod(variant, VARIANT_COUNT));
    }

    public int getRole() {
        return Mth.clamp(this.entityData.get(DATA_ROLE), ROLE_HOUSE_RESIDENT, ROLE_STATION_TRADER);
    }

    public void setRole(int role) {
        int clamped = Mth.clamp(role, ROLE_HOUSE_RESIDENT, ROLE_STATION_TRADER);
        // Legacy depot merchants become ordinary residents; the terminal has no trading.
        if (clamped >= ROLE_TRADER_FUEL && clamped <= ROLE_TRADER_GEAR) clamped = ROLE_DEPOT_RESIDENT;
        retireTradingCustomer();
        this.entityData.set(DATA_ROLE, clamped);
        if (clamped == ROLE_DEPOT_RESIDENT) {
            this.setCustomName(Component.literal("Житель Северной"));
            this.setCustomNameVisible(false);
        }
        this.offers = null;
        if (clamped >= ROLE_TRADER_FUEL) {
            String nameKey = switch (clamped) {
                case ROLE_STATION_TRADER -> "entity.snowyrails.survivor.station_trader";
                case ROLE_TRADER_FUEL -> "entity.snowyrails.survivor.trader_fuel";
                case ROLE_TRADER_MEDIC -> "entity.snowyrails.survivor.trader_medic";
                default -> "entity.snowyrails.survivor.trader_gear";
            };
            this.setCustomName(Component.translatable(nameKey).withStyle(ChatFormatting.GOLD));
            this.setCustomNameVisible(true);
        }
    }

    public boolean isVasya(){return this.entityData.get(DATA_VASYA)&&getRole()==ROLE_STATION_TRADER;}
    public void setVasya(boolean value){
        this.entityData.set(DATA_VASYA,value);
        if(value){setCustomName(Component.literal("Вася"));setCustomNameVisible(true);}
    }

    public boolean isTrader() {
        return getRole() >= ROLE_TRADER_FUEL;
    }

    // Keep the selection/raycast hitbox for right-click trading, but no combat/body collision.
    @Override public boolean isInvulnerableTo(DamageSource source){return isTrader()||super.isInvulnerableTo(source);}
    @Override public boolean hurt(DamageSource source,float amount){return !isTrader()&&super.hurt(source,amount);}
    @Override public boolean isAttackable(){return !isTrader()&&super.isAttackable();}
    @Override public boolean canBeHitByProjectile(){return !isTrader()&&super.canBeHitByProjectile();}
    @Override public boolean isPushable(){return !isTrader()&&super.isPushable();}
    @Override public boolean canBeCollidedWith(){return !isTrader()&&super.canBeCollidedWith();}
    @Override public boolean canCollideWith(net.minecraft.world.entity.Entity other){
        return !isTrader()&&!(other instanceof SurvivorEntity s&&s.isTrader())&&super.canCollideWith(other);
    }
    @Override public void push(net.minecraft.world.entity.Entity other){
        if(!isTrader()&&!(other instanceof SurvivorEntity s&&s.isTrader()))super.push(other);
    }
    @Override public void push(double x,double y,double z){if(!isTrader())super.push(x,y,z);}
    @Override public void knockback(double strength,double x,double z){if(!isTrader())super.knockback(strength,x,z);}

    public void configureForHouse(BlockPos home, int radius, int variant) {
        this.homePos = home.immutable();
        this.homeRadius = Mth.clamp(radius, 2, 12);
        this.setVariant(variant);
        this.setRole(ROLE_HOUSE_RESIDENT);
        this.setPersistenceRequired();
    }

    public void configureForDepot(BlockPos home, int radius, int variant, int role) {
        this.homePos = home.immutable();
        this.homeRadius = Mth.clamp(radius, 1, 14);
        this.setVariant(variant);
        this.setRole(role);
        this.setPersistenceRequired();
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, @Nullable SpawnGroupData spawnData,
                                        @Nullable CompoundTag tag) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, spawnData, tag);
        if (this.homePos == null) {
            this.homePos = this.blockPosition();
            this.setVariant(level.getRandom().nextInt(VARIANT_COUNT));
        }
        return data;
    }

    /** Server interaction and stale customer ownership use the same eligibility rule. */
    public boolean canTradeWith(Player player) {
        return player != null && this.isAlive() && player.isAlive() && !player.isRemoved() && !player.isSpectator()
                && player.level() == this.level() && player.distanceToSqr(this) <= 64.0
                && !com.snowyrails.cold.PlayerActionState.isIncapacitated(player);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!player.isAlive() || player.isSpectator()
                || com.snowyrails.cold.PlayerActionState.isIncapacitated(player)) {
            return InteractionResult.PASS;
        }
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!this.level().isClientSide) {
            if (isTrader() && canTradeWith(player)) {
                if (this.tradingPlayer != null && !canTradeWith(this.tradingPlayer)) {
                    retireTradingCustomer();
                }
                if (this.tradingPlayer == null) {
                    restockIfNeeded();
                    this.setTradingPlayer(player);
                    this.openTradingScreen(player, this.getDisplayName(), 1);
                } else {
                    player.displayClientMessage(
                            Component.translatable("message.snowyrails.trader.busy").withStyle(ChatFormatting.YELLOW),
                            true
                    );
                }
                return InteractionResult.CONSUME;
            }

            long now = this.level().getGameTime();
            if (now - lastTalkTick >= 35L) {
                lastTalkTick = now;
                RandomSource rng = this.getRandom();
                if (getRole() == ROLE_DEPOT_RESIDENT) {
                    int line = 1 + rng.nextInt(DEPOT_DIALOGUE_COUNT);
                    player.displayClientMessage(
                            Component.translatable("message.snowyrails.survivor.depot_talk_" + line)
                                    .withStyle(ChatFormatting.GOLD),
                            true
                    );
                } else {
                    int line = 1 + rng.nextInt(HOUSE_DIALOGUE_COUNT);
                    player.displayClientMessage(
                            Component.translatable("message.snowyrails.survivor.talk_" + line)
                                    .withStyle(ChatFormatting.GOLD),
                            true
                    );
                }
            }
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    @Override
    public void die(DamageSource cause) {
        this.setTradingPlayer(null);
        super.die(cause);
    }

    @Override
    public void remove(RemovalReason reason) {
        this.setTradingPlayer(null);
        super.remove(reason);
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    @Override
    protected boolean shouldDropLoot() {
        return false; // Zero loot incentive to harm peaceful survivors or traders
    }

    @Override
    public boolean shouldDropExperience() {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Vasya",isVasya());
        tag.putInt("Variant", getVariant());
        tag.putInt("Role", getRole());
        if(getRole()==ROLE_STATION_TRADER && offers!=null) {
            tag.put("MoneyOffers",offers.createTag());tag.putLong("MoneyRestock",lastRestockTick);
        }
        tag.putInt("HomeRadius", homeRadius);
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
        // Reused entities must not inherit a previous trader role, offers or customer.
        setRole(tag.contains("Role")?tag.getInt("Role"):ROLE_HOUSE_RESIDENT);
        if(getRole()==ROLE_STATION_TRADER && tag.contains("MoneyOffers")) {
            offers=new MerchantOffers(tag.getCompound("MoneyOffers"));
            lastRestockTick=Math.max(0L,Math.min(level().getGameTime(),tag.getLong("MoneyRestock")));
        }
        setVasya(tag.getBoolean("Vasya"));
        homeRadius = Mth.clamp(tag.contains("HomeRadius") ? tag.getInt("HomeRadius") : 4, 1, 14);
        homePos=null;
        lastTalkTick=-200L;
        if (tag.contains("HomeX")&&tag.contains("HomeY")&&tag.contains("HomeZ")) {
            homePos = new BlockPos(tag.getInt("HomeX"), tag.getInt("HomeY"), tag.getInt("HomeZ"));
        }
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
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
        this.playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.14F, 0.96F + random.nextFloat() * 0.08F);
    }

    // ==================== MERCHANT IMPLEMENTATION (DEPOT TRADERS) ====================

    public void restockIfNeeded() {
        if(level().isClientSide)return;
        long now = this.level().getGameTime();
        if (this.offers != null && now - lastRestockTick >= 6000L) {
            for (MerchantOffer offer : this.offers) {
                offer.resetUses();
            }
            lastRestockTick = now;
        }
    }

    @Override public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && tradingPlayer != null && !canTradeWith(tradingPlayer)) {
            retireTradingCustomer();
        }
        if(isTrader()) {
            clearFire();setAirSupply(getMaxAirSupply());
            if(!level().isClientSide&&isAlive()&&getHealth()<getMaxHealth())setHealth(getMaxHealth());
        }
        if(!level().isClientSide&&getRole()==ROLE_STATION_TRADER) {
            int station=getPersistentData().getInt("DoublesStation");
            // Old frozen UUID slots were retired in 0.23.0. The restored generation
            // has independent saved slots; late-loading old copies must not survive.
            if((station==1||station==2)&&getPersistentData().getInt("DoublesStationRevision")<1){discard();return;}
        }
        if(level() instanceof net.minecraft.server.level.ServerLevel server) {
            var route=com.snowyrails.world.RouteSavedData.get(server);
            if(route.isInitialized())for(int station=1;station<=3;station++) {
                double x=homePos==null?getX():homePos.getX(),z=homePos==null?getZ():homePos.getZ();
                if(((station==3&&!isVasya())||getRole()!=ROLE_STATION_TRADER)&&Math.abs(x-route.getOriginX())<=150&&Math.abs(z-route.getOriginZ()-station*5000)<=140) {
                    discard();return;
                }
            }
        }
        if(!level().isClientSide&&getRole()==ROLE_STATION_TRADER&&getPersistentData().getInt("DoublesStation")==3&&!isVasya())discard();
    }

    private MerchantOffers buildOffersForRole(int role) {
        MerchantOffers list = new MerchantOffers();
        switch (role) {
            case ROLE_STATION_TRADER -> { return com.snowyrails.economy.DublesEconomy.offers(); }
            case ROLE_TRADER_FUEL -> {
                list.add(new MerchantOffer(new ItemStack(ModItems.SCRAP_METAL.get(), 2),
                        new ItemStack(Items.COAL, 6), 64, 0, 0.0F));
                list.add(new MerchantOffer(new ItemStack(ModItems.SCRAP_METAL.get(), 3),
                        new ItemStack(ModItems.TRAIN_COAL.get(), 3), 64, 0, 0.0F));
                list.add(new MerchantOffer(new ItemStack(Items.IRON_INGOT, 3),
                        new ItemStack(ModItems.TRAIN_COAL.get(), 4), 64, 0, 0.0F));
                list.add(new MerchantOffer(new ItemStack(ModItems.THICK_FABRIC.get(), 4),
                        new ItemStack(ModItems.TRAIN_COAL.get(), 2), 64, 0, 0.0F));
                list.add(new MerchantOffer(new ItemStack(ModItems.SCRAP_METAL.get(), 6),
                        new ItemStack(ModItems.COPPER_WIRING.get(), 2),
                        new ItemStack(ModItems.COAL_BRIQUETTE.get(), 1), 32, 0, 0.0F));
                list.add(new MerchantOffer(new ItemStack(Items.COAL, 12),
                        new ItemStack(ModItems.COAL_BRIQUETTE.get(), 1), 64, 0, 0.0F));
            }
            case ROLE_TRADER_MEDIC -> {
                list.add(new MerchantOffer(new ItemStack(ModItems.THICK_FABRIC.get(), 1),
                        new ItemStack(ModItems.BANDAGE.get(), 3), 64, 0, 0.0F));
                list.add(new MerchantOffer(new ItemStack(ModItems.WOLF_PELT.get(), 2),
                        new ItemStack(Items.BREAD, 8), 64, 0, 0.0F));
                list.add(new MerchantOffer(new ItemStack(ModItems.SCRAP_METAL.get(), 2),
                        new ItemStack(Items.COOKED_BEEF, 6), 64, 0, 0.0F));
                list.add(new MerchantOffer(new ItemStack(ModItems.THICK_FABRIC.get(), 3),
                        new ItemStack(ModItems.SCRAP_METAL.get(), 2),
                        new ItemStack(ModItems.MEDKIT.get(), 1), 32, 0, 0.0F));
                list.add(new MerchantOffer(new ItemStack(ModItems.REINFORCED_CLOTH.get(), 3),
                        new ItemStack(ModItems.THERMAL_LINING.get(), 2),
                        new ItemStack(ModItems.ARMY_MEDKIT.get(), 1), 24, 0, 0.0F));
                list.add(new MerchantOffer(new ItemStack(ModItems.CRYO_ALLOY.get(), 2),
                        new ItemStack(Items.GOLDEN_APPLE, 2), 16, 0, 0.0F));
            }
            case ROLE_TRADER_GEAR -> {
                list.add(new MerchantOffer(new ItemStack(ModItems.SCRAP_METAL.get(), 2),
                        new ItemStack(ModItems.AMMO_BULLET.get(), 12), 64, 0, 0.0F));
                list.add(new MerchantOffer(new ItemStack(Items.IRON_INGOT, 2),
                        new ItemStack(ModItems.AMMO_BULLET.get(), 16), 64, 0, 0.0F));
                list.add(new MerchantOffer(new ItemStack(ModItems.SCRAP_METAL.get(), 5),
                        new ItemStack(ModItems.CROWBAR.get(), 1), 16, 0, 0.0F));
                list.add(new MerchantOffer(new ItemStack(ModItems.SCRAP_METAL.get(), 6),
                        new ItemStack(ModItems.THICK_FABRIC.get(), 3),
                        new ItemStack(ModItems.FIRE_AXE.get(), 1), 16, 0, 0.0F));
                list.add(new MerchantOffer(new ItemStack(ModItems.SCRAP_METAL.get(), 6),
                        new ItemStack(ModItems.COPPER_WIRING.get(), 3),
                        new ItemStack(ModItems.SCRAP_PISTOL.get(), 1), 12, 0, 0.0F));
                list.add(new MerchantOffer(new ItemStack(ModItems.CRYO_ALLOY.get(), 4),
                        new ItemStack(ModItems.HEATING_COIL.get(), 2),
                        new ItemStack(ModItems.HUNTING_RIFLE.get(), 1), 12, 0, 0.0F));
                list.add(new MerchantOffer(new ItemStack(ModItems.CRYO_ALLOY.get(), 3),
                        new ItemStack(ModItems.POLAR_MEMBRANE.get(), 2),
                        new ItemStack(ModItems.ICE_PICK.get(), 1), 12, 0, 0.0F));
            }
            default -> {
            }
        }
        return list;
    }

    /** Revoke first, then refund only a menu actually bound to this merchant/customer. */
    private void retireTradingCustomer(){
        Player previous=this.tradingPlayer;this.tradingPlayer=null;
        if(previous instanceof net.minecraft.server.level.ServerPlayer serverPlayer
                &&serverPlayer.containerMenu instanceof com.snowyrails.menu.SurvivorMerchantMenu menu
                &&menu.belongsTo(this,previous))serverPlayer.closeContainer();
    }

    /** Scope vanilla MerchantMenu.removed's unqualified setTradingPlayer(null) to its customer. */
    public void removeTradingMenu(Player customer,Runnable vanillaRemoval){
        Player previous=removingMenuCustomer;removingMenuCustomer=customer;
        try{vanillaRemoval.run();}finally{removingMenuCustomer=previous;}
    }

    @Override
    public void openTradingScreen(Player player,Component title,int level){
        if(player==null||getTradingPlayer()!=player)return;
        var id=player.openMenu(new net.minecraft.world.SimpleMenuProvider(
                (containerId,inventory,viewer)->new com.snowyrails.menu.SurvivorMerchantMenu(containerId,inventory,this),title));
        if(id.isPresent()){
            var catalogue=getOffers();
            if(!catalogue.isEmpty())player.sendMerchantOffers(id.getAsInt(),catalogue,level,getVillagerXp(),showProgressBar(),canRestock());
        }else if(this.tradingPlayer==player){
            this.tradingPlayer=null; // A refused open must not leave an invisible busy customer.
        }
    }

    @Override
    public void setTradingPlayer(@Nullable Player player) {
        if(player==null&&removingMenuCustomer!=null&&this.tradingPlayer!=removingMenuCustomer)return;
        this.tradingPlayer = player;
    }

    @Nullable
    @Override
    public Player getTradingPlayer() {
        // Vanilla MerchantMenu.stillValid consults this getter for every server click.
        // Do not leave a one-AI-tick window after freeze, death, movement or removal.
        // Keep the raw owner until aiStep/removed can close the menu and refund payment.
        return isTrader() && tradingPlayer != null && canTradeWith(tradingPlayer) ? tradingPlayer : null;
    }

    @Override
    public MerchantOffers getOffers() {
        if (this.offers == null) {
            this.offers = buildOffersForRole(getRole());
            this.lastRestockTick = this.level().getGameTime();
        }
        if(!level().isClientSide&&getRole()==ROLE_STATION_TRADER&&getPersistentData().getInt("DoublesStation")==2)
            com.snowyrails.economy.DublesEconomy.addVillageDrinks(this.offers);
        return this.offers;
    }

    @Override
    public void overrideOffers(MerchantOffers offers) {
        this.offers = offers;
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        offer.increaseUses();
        this.playSound(SoundEvents.VILLAGER_YES, 0.7F, 0.95F + this.random.nextFloat() * 0.1F);
    }

    @Override
    public void notifyTradeUpdated(ItemStack stack) {
        // Silent, crisp barter UI
    }

    @Override
    public int getVillagerXp() {
        return 0;
    }

    @Override
    public void overrideXp(int xp) {
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_YES;
    }

    @Override
    public boolean isClientSide() {
        return this.level().isClientSide;
    }

    /**
     * Keeps survivors calmly wandering inside their warm house / Depot stall.
     * Depot traders stay right behind their counter and pause while trading.
     */
    private static final class StayInWarmHomeGoal extends Goal {
        private final SurvivorEntity mob;
        private final double speed;
        private double tx, ty, tz;
        private int cooldown = 40;

        StayInWarmHomeGoal(SurvivorEntity mob, double speed) {
            this.mob = mob;
            this.speed = speed;
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (mob.tradingPlayer != null) {
                mob.getNavigation().stop();
                return false;
            }
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            BlockPos home = mob.homePos != null ? mob.homePos : mob.blockPosition();
            double distSqr = mob.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
            if (mob.isTrader()) {
                if (distSqr <= 1.8) {
                    cooldown = 60;
                    return false;
                }
                tx = home.getX() + 0.5;
                ty = home.getY();
                tz = home.getZ() + 0.5;
                return true;
            }
            Vec3 dest;
            if (distSqr > (double) (mob.homeRadius * mob.homeRadius)) {
                dest = DefaultRandomPos.getPosTowards(mob, 6, 2, Vec3.atBottomCenterOf(home), Math.PI / 2.0);
                if (dest == null) {
                    tx = home.getX() + 0.5;
                    ty = home.getY();
                    tz = home.getZ() + 0.5;
                    return true;
                }
            } else {
                dest = DefaultRandomPos.getPos(mob, Math.max(2, mob.homeRadius - 1), 1);
                if (dest != null && dest.distanceToSqr(home.getX() + 0.5, home.getY(), home.getZ() + 0.5)
                        > (double) (mob.homeRadius * mob.homeRadius)) {
                    dest = null;
                }
            }
            if (dest == null) {
                cooldown = 50;
                return false;
            }
            tx = dest.x;
            ty = dest.y;
            tz = dest.z;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return mob.tradingPlayer == null && !mob.getNavigation().isDone();
        }

        @Override
        public void start() {
            mob.getNavigation().moveTo(tx, ty, tz, speed);
        }

        @Override
        public void stop() {
            cooldown = 80 + mob.getRandom().nextInt(120);
        }
    }
}
