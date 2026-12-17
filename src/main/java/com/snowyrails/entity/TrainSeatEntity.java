package com.snowyrails.entity;

import com.snowyrails.block.TrainChairBlock;
import com.snowyrails.block.TrainSofaBlock;
import com.snowyrails.registry.ModEntities;
import com.snowyrails.train.TrainSavedData;
import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

import java.util.List;

/**
 * Lightweight invisible seat entity supporting both stationary world chairs
 * and chairs/sofas mounted on a moving Valkyrien Skies 2 train ship.
 *
 * When placed on a VS2 ship, this entity lives natively inside the SHIPYARD at the
 * chair's exact block coordinate (paired with VS2's DefaultShipyardEntityHandler).
 * VS2 then drives camera positioning, local & remote player rendering via 60Hz+ renderTransform,
 * and WorldEntityHandler#positionSetFromVehicle automatically with ZERO backward drift!
 */
public class TrainSeatEntity extends Entity {
    private BlockPos anchorPos = BlockPos.ZERO;
    private long shipId = -1L;
    private boolean shipyardSeat = false;
    private Direction facing = Direction.NORTH;
    private double yOffset = 0.24;
    private double forwardNudge = 0.04;

    public TrainSeatEntity(EntityType<? extends TrainSeatEntity> type, Level level) {
        super(type, level);
        this.blocksBuilding = false;
        this.noPhysics = true;
        this.setInvulnerable(true);
    }

    public long getBoundShipId() {
        return shipId;
    }

    /** Removal ownership uses the saved anchor, never a seated player's current world-space position. */
    public boolean belongsToTrain(TrainSavedData train){
        if(!train.hasTrain())return false;
        if(train.isVsAssembled())return shipId==train.getShipId();
        return shipId<0&&anchorPos.getX()>=train.getShipMinX()&&anchorPos.getX()<=train.getShipMaxX()
                &&anchorPos.getY()>=train.getShipMinY()&&anchorPos.getY()<=train.getShipMaxY()
                &&anchorPos.getZ()>=train.getShipMinZ()&&anchorPos.getZ()<=train.getShipMaxZ();
    }

    public static InteractionResult trySit(ServerLevel level, BlockPos pos, Direction facing, Player player,
                                           double yOffset, double forwardNudge) {
        if (player==null||player.level()!=level||!player.isAlive()||player.isRemoved()
                ||player.isShiftKeyDown()||player.isSpectator()||player.isPassenger()
                ||com.snowyrails.cold.PlayerActionState.isIncapacitated(player)
                ||!validOffsets(yOffset,forwardNudge)||!level.isLoaded(pos)) {
            return InteractionResult.PASS;
        }

        BlockState live=level.getBlockState(pos);
        if(!(live.getBlock() instanceof TrainChairBlock)&&!(live.getBlock() instanceof TrainSofaBlock))return InteractionResult.PASS;
        if(!com.snowyrails.train.ShipInteractionReach.canReach(player,level,pos,.5,49))return InteractionResult.PASS;
        facing=live.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING);
        long shipId = resolveShipId(level, pos);
        boolean inShipyard = shipId >= 0L && ValkyrienSkiesBridge.isBlockInShipyard(level, pos);
        Vec3 localSeat = computeAnchorSeatPos(pos, facing, yOffset, forwardNudge);
        Vec3 worldSeat = computeWorldSeatPos(level, shipId, pos, facing, yOffset, forwardNudge);

        if(worldSeat==null)return InteractionResult.PASS; // Never spawn/mount at a raw shipyard fallback.

        // Don't sit directly on top of the sleeping black cat (cat is a world-space entity)
        List<TrainCatEntity> cats = level.getEntitiesOfClass(
                TrainCatEntity.class,
                AABB.ofSize(worldSeat.add(0.0, 0.25, 0.0), 0.72, 0.9, 0.72)
        );
        if (!cats.isEmpty()) {
            player.displayClientMessage(
                    Component.translatable("message.snowyrails.seat.cat_sleeping").withStyle(ChatFormatting.GOLD),
                    true
            );
            return InteractionResult.CONSUME;
        }

        // Prevent double-booking the same seat cushion (check in the coordinate space where seats live)
        Vec3 seatCheckCenter = inShipyard ? localSeat : worldSeat;
        List<TrainSeatEntity> existing = level.getEntitiesOfClass(
                TrainSeatEntity.class,
                AABB.ofSize(seatCheckCenter, 0.65, 0.8, 0.65)
        );
        for (TrainSeatEntity seat : existing) {
            if (seat.isVehicle()) {
                if (seat.hasPassenger(player)) {
                    return InteractionResult.CONSUME;
                }
                player.displayClientMessage(
                        Component.translatable("message.snowyrails.seat.occupied").withStyle(ChatFormatting.YELLOW),
                        true
                );
                return InteractionResult.CONSUME;
            }
            seat.discard();
        }

        TrainSeatEntity seat = ModEntities.TRAIN_SEAT.get().create(level);
        if (seat == null) {
            return InteractionResult.PASS;
        }
        seat.anchorPos = pos.immutable();
        seat.shipId = shipId;
        seat.shipyardSeat = inShipyard;
        seat.facing = facing;
        seat.yOffset = yOffset;
        seat.forwardNudge = forwardNudge;

        float yaw = facing.toYRot();
        // CRITICAL: keep VS2 ship seats in SHIPYARD coordinates so VSGameUtils.getShipMountedToData
        // binds the seated player directly to the ship's smooth 60Hz+ renderTransform!
        Vec3 spawnPos = inShipyard ? localSeat : worldSeat;
        seat.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, yaw, 0.0F);
        if(!level.addFreshEntity(seat)){seat.discard();return InteractionResult.PASS;}

        // Clear any stale world-dragging info before mounting so co-op sync stays crisp
        ValkyrienSkiesBridge.clearEntityDragState(player);

        // Orient player forward along the chair naturally (player can still freely look around)
        float previousYaw=player.getYRot(),previousPitch=player.getXRot(),previousHead=player.getYHeadRot();
        if(!player.startRiding(seat,true)){
            seat.discard();
            // Forge's cancelled mount hook can restore previous-tick angles; keep the caller's live view.
            player.setYRot(previousYaw);player.setXRot(previousPitch);player.setYHeadRot(previousHead);
            return InteractionResult.PASS;
        }
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        if (player instanceof ServerPlayer sp) {
            level.getChunkSource().move(sp);
        }
        return InteractionResult.CONSUME;
    }

    public static long resolveShipId(ServerLevel level, BlockPos pos) {
        // Saved ship ownership still matters when the runtime is absent: do not mount it as a static chair.
        long id=ValkyrienSkiesBridge.isAvailable()?ValkyrienSkiesBridge.getShipIdManagingPos(level,pos):-1L;
        if (id >= 0L) {
            return id;
        }
        if (level.dimension() == Level.OVERWORLD) {
            TrainSavedData data = TrainSavedData.get(level);
            if (data.isVsAssembled()
                    && pos.getX() >= (long)data.getShipMinX() - 2 && pos.getX() <= (long)data.getShipMaxX() + 2
                    && pos.getY() >= (long)data.getShipMinY() - 2 && pos.getY() <= (long)data.getShipMaxY() + 2
                    && pos.getZ() >= (long)data.getShipMinZ() - 2 && pos.getZ() <= (long)data.getShipMaxZ() + 2) {
                return data.getShipId();
            }
        }
        return -1L;
    }

    private static boolean validOffsets(double y,double nudge){
        return Double.isFinite(y)&&y>=0&&y<=1&&Double.isFinite(nudge)&&Math.abs(nudge)<=.5;
    }
    private static boolean finite(Vector3d point){return point!=null&&Double.isFinite(point.x)&&Double.isFinite(point.y)&&Double.isFinite(point.z);}

    private static Vec3 computeAnchorSeatPos(BlockPos pos, Direction facing, double yOffset, double forwardNudge) {
        return new Vec3(
                pos.getX() + 0.5 + facing.getStepX() * forwardNudge,
                pos.getY() + yOffset,
                pos.getZ() + 0.5 + facing.getStepZ() * forwardNudge
        );
    }

    @org.jetbrains.annotations.Nullable
    private static Vec3 computeWorldSeatPos(ServerLevel level, long shipId, BlockPos pos,
                                            Direction facing, double yOffset, double forwardNudge) {
        Vec3 anchor = computeAnchorSeatPos(pos, facing, yOffset, forwardNudge);
        if(shipId>=0L){
            if(!ValkyrienSkiesBridge.isAvailable())return null;
            Vector3d w=ValkyrienSkiesBridge.shipToWorld(level,shipId,anchor.x,anchor.y,anchor.z);
            return finite(w)?new Vec3(w.x,w.y,w.z):null;
        }
        return anchor;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            // Native shipyard seat stays pinned in shipyard space; VS2 transforms passengers smoothly every frame.
            return;
        }

        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        // Clean up immediately once empty
        if (!this.isVehicle()) {
            this.discard();
            return;
        }

        // Verify the seat block still exists
        if (serverLevel.isLoaded(this.anchorPos)) {
            Block block = serverLevel.getBlockState(this.anchorPos).getBlock();
            if (!(block instanceof TrainChairBlock) && !(block instanceof TrainSofaBlock)) {
                this.ejectPassengers();
                this.discard();
                return;
            }
        }

        if (this.shipId >= 0L && ValkyrienSkiesBridge.isAvailable()) {
            if (ValkyrienSkiesBridge.getShipById(serverLevel, this.shipId) == null) {
                this.ejectPassengers();
                this.discard();
                return;
            }

            if (this.shipyardSeat) {
                // Keep seat anchored strictly at its stationary shipyard coordinate.
                // VS2 WorldEntityHandler#positionSetFromVehicle converts passenger coords to world space.
                Vec3 anchor = computeAnchorSeatPos(this.anchorPos, this.facing, this.yOffset, this.forwardNudge);
                if (this.distanceToSqr(anchor) > 1.0E-4) {
                    this.setPos(anchor.x, anchor.y, anchor.z);
                }
                this.setDeltaMovement(Vec3.ZERO);

                // Ensure every seated ServerPlayer keeps updating their own loaded chunk area as the train moves!
                for (Entity passenger : this.getPassengers()) {
                    if (passenger instanceof ServerPlayer sp) {
                        Vec3 worldSeat = computeWorldSeatPos(serverLevel, this.shipId, this.anchorPos,
                                this.facing, this.yOffset, this.forwardNudge);
                        if(worldSeat==null)continue;
                        if (sp.distanceToSqr(worldSeat) > 0.25) {
                            this.positionRider(sp);
                        }
                        if ((this.tickCount + sp.getId()) % 4 == 0) {
                            serverLevel.getChunkSource().move(sp);
                        }
                    }
                }
            } else {
                // Legacy world-space fallback if seat was loaded from an older world save
                Vec3 target = computeWorldSeatPos(serverLevel, this.shipId, this.anchorPos,
                        this.facing, this.yOffset, this.forwardNudge);
                if(target==null)return; // Keep the last location while transform lookup is unavailable.
                this.setPos(target.x, target.y, target.z);
                for (Entity passenger : this.getPassengers()) {
                    this.positionRider(passenger);
                    if (passenger instanceof ServerPlayer sp) {
                        serverLevel.getChunkSource().move(sp);
                    }
                }
            }
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!this.level().isClientSide && passenger instanceof ServerPlayer sp && this.level() instanceof ServerLevel sl) {
            // Prevent stale VS2 ship-dragging relative positions from freezing remote players after dismount
            ValkyrienSkiesBridge.clearEntityDragState(sp);
            sl.getChunkSource().move(sp);
        }
    }

    @Override
    public double getPassengersRidingOffset() {
        return 0.0D;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (this.level() instanceof ServerLevel serverLevel) {
            // Guard against dismounting into the shipyard void if ship was deleted
            if (this.shipId >= 0L && (!ValkyrienSkiesBridge.isAvailable()
                    || ValkyrienSkiesBridge.getShipById(serverLevel, this.shipId) == null)) {
                return passenger.position();
            }

            if (serverLevel.isLoaded(this.anchorPos)) {
                // Pick the first clear adjacent walkable aisle spot in ship-space (never dismount outside window!)
                Direction[] order = {
                        this.facing,
                        this.facing.getClockWise(),
                        this.facing.getCounterClockWise(),
                        this.facing.getOpposite()
                };
                for (Direction dir : order) {
                    BlockPos cand = this.anchorPos.relative(dir);
                    if(!serverLevel.isLoaded(cand)||!serverLevel.isLoaded(cand.above())||!serverLevel.isLoaded(cand.below()))continue;
                    BlockState feet = serverLevel.getBlockState(cand);
                    BlockState head = serverLevel.getBlockState(cand.above());
                    BlockState floor = serverLevel.getBlockState(cand.below());
                    boolean feetFree = feet.getCollisionShape(serverLevel, cand).isEmpty();
                    boolean headFree = head.getCollisionShape(serverLevel, cand.above()).isEmpty();
                    boolean floorSolid = !floor.getCollisionShape(serverLevel, cand.below()).isEmpty();
                    if (feetFree && headFree && floorSolid) {
                        double sx = cand.getX() + 0.5;
                        double sy = cand.getY() + 0.08;
                        double sz = cand.getZ() + 0.5;
                        if (this.shipId >= 0L && ValkyrienSkiesBridge.isAvailable()) {
                            Vector3d w = ValkyrienSkiesBridge.shipToWorld(serverLevel, this.shipId, sx, sy, sz);
                            if (finite(w)) {
                                return new Vec3(w.x, w.y, w.z);
                            }
                            return passenger.position();
                        }
                        return new Vec3(sx, sy, sz);
                    }
                }
            }

            if (this.shipId >= 0L && ValkyrienSkiesBridge.isAvailable()) {
                Vec3 w = computeWorldSeatPos(serverLevel, this.shipId, this.anchorPos,
                        this.facing, this.yOffset + 0.55, this.forwardNudge);
                return w!=null?w:passenger.position();
            }
        }
        return new Vec3(this.getX(), this.getY() + 0.55, this.getZ());
    }

    @Override
    public boolean canRiderInteract() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.anchorPos = new BlockPos(tag.getInt("AnchorX"), tag.getInt("AnchorY"), tag.getInt("AnchorZ"));
        this.shipId = tag.contains("ShipId") ? tag.getLong("ShipId") : -1L;
        this.shipyardSeat = tag.contains("ShipyardSeat")
                ? tag.getBoolean("ShipyardSeat")
                : (this.shipId >= 0L && ValkyrienSkiesBridge.isPosInShipyard(this.level(), this.getX(), this.getY(), this.getZ()));
        Direction parsed = Direction.byName(tag.getString("Facing"));
        this.facing = (parsed != null && parsed.getAxis().isHorizontal()) ? parsed : Direction.NORTH;
        this.yOffset = tag.contains("YOffset") ? tag.getDouble("YOffset") : 0.24;
        this.forwardNudge = tag.contains("ForwardNudge") ? tag.getDouble("ForwardNudge") : 0.04;
        if(!validOffsets(this.yOffset,this.forwardNudge)){this.yOffset=.24;this.forwardNudge=.04;}
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("AnchorX", this.anchorPos.getX());
        tag.putInt("AnchorY", this.anchorPos.getY());
        tag.putInt("AnchorZ", this.anchorPos.getZ());
        tag.putLong("ShipId", this.shipId);
        tag.putBoolean("ShipyardSeat", this.shipyardSeat);
        tag.putString("Facing", this.facing.getName());
        tag.putDouble("YOffset", this.yOffset);
        tag.putDouble("ForwardNudge", this.forwardNudge);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        // Match VS2 ShipMountingEntity's standard ClientboundAddEntityPacket for shipyard tracking compatibility
        return new ClientboundAddEntityPacket(this);
    }
}
