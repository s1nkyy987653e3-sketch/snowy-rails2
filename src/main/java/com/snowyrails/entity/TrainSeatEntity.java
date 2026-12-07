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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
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
import net.minecraftforge.network.NetworkHooks;
import org.joml.Vector3d;

import java.util.List;

/**
 * Lightweight invisible seat entity supporting both stationary world chairs
 * and chairs/sofas mounted on a moving Valkyrien Skies 2 train ship.
 */
public class TrainSeatEntity extends Entity {
    private BlockPos anchorPos = BlockPos.ZERO;
    private long shipId = -1L;
    private Direction facing = Direction.NORTH;
    private double yOffset = 0.24;
    private double forwardNudge = 0.04;

    // Client-side smooth interpolation for gliding at full train speed
    private int lerpSteps = 0;
    private double lerpX;
    private double lerpY;
    private double lerpZ;

    public TrainSeatEntity(EntityType<? extends TrainSeatEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setInvulnerable(true);
    }

    public static InteractionResult trySit(ServerLevel level, BlockPos pos, Direction facing, Player player,
                                           double yOffset, double forwardNudge) {
        if (player.isShiftKeyDown() || player.isSpectator()) {
            return InteractionResult.PASS;
        }

        long shipId = resolveShipId(level, pos);
        Vec3 worldSeat = computeWorldSeatPos(level, shipId, pos, facing, yOffset, forwardNudge);

        // Don't sit directly on top of the sleeping black cat!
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

        // Prevent double-booking the same seat cushion
        List<TrainSeatEntity> existing = level.getEntitiesOfClass(
                TrainSeatEntity.class,
                AABB.ofSize(worldSeat, 0.65, 0.8, 0.65)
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
        seat.facing = facing;
        seat.yOffset = yOffset;
        seat.forwardNudge = forwardNudge;
        float yaw = facing.toYRot();
        seat.moveTo(worldSeat.x, worldSeat.y, worldSeat.z, yaw, 0.0F);
        level.addFreshEntity(seat);

        // Orient player forward along the chair naturally (player can still freely look around)
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
        player.startRiding(seat, true);
        return InteractionResult.CONSUME;
    }

    public static long resolveShipId(ServerLevel level, BlockPos pos) {
        if (!ValkyrienSkiesBridge.isAvailable()) {
            return -1L;
        }
        long id = ValkyrienSkiesBridge.getShipIdManagingPos(level, pos);
        if (id >= 0L) {
            return id;
        }
        if (level.dimension() == Level.OVERWORLD) {
            TrainSavedData data = TrainSavedData.get(level);
            if (data.isVsAssembled()
                    && pos.getX() >= data.getShipMinX() - 2 && pos.getX() <= data.getShipMaxX() + 2
                    && pos.getY() >= data.getShipMinY() - 2 && pos.getY() <= data.getShipMaxY() + 2
                    && pos.getZ() >= data.getShipMinZ() - 2 && pos.getZ() <= data.getShipMaxZ() + 2) {
                return data.getShipId();
            }
        }
        return -1L;
    }

    private static Vec3 computeWorldSeatPos(ServerLevel level, long shipId, BlockPos pos,
                                            Direction facing, double yOffset, double forwardNudge) {
        double sx = pos.getX() + 0.5 + facing.getStepX() * forwardNudge;
        double sy = pos.getY() + yOffset;
        double sz = pos.getZ() + 0.5 + facing.getStepZ() * forwardNudge;
        if (shipId >= 0L && ValkyrienSkiesBridge.isAvailable()) {
            Vector3d w = ValkyrienSkiesBridge.shipToWorld(level, shipId, sx, sy, sz);
            if (w != null) {
                return new Vec3(w.x, w.y, w.z);
            }
        }
        return new Vec3(sx, sy, sz);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (this.lerpSteps > 0) {
                double nx = this.getX() + (this.lerpX - this.getX()) / this.lerpSteps;
                double ny = this.getY() + (this.lerpY - this.getY()) / this.lerpSteps;
                double nz = this.getZ() + (this.lerpZ - this.getZ()) / this.lerpSteps;
                this.lerpSteps--;
                this.setPos(nx, ny, nz);
            }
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

        // Follow the moving VS2 ship smoothly every tick
        if (this.shipId >= 0L && ValkyrienSkiesBridge.isAvailable()) {
            if (ValkyrienSkiesBridge.getShipById(serverLevel, this.shipId) == null) {
                this.ejectPassengers();
                this.discard();
                return;
            }
            Vec3 target = computeWorldSeatPos(serverLevel, this.shipId, this.anchorPos,
                    this.facing, this.yOffset, this.forwardNudge);
            double vx = target.x - this.getX();
            double vy = target.y - this.getY();
            double vz = target.z - this.getZ();
            this.setDeltaMovement(vx, vy, vz);
            if (vx * vx + vy * vy + vz * vz > 1.0E-6) {
                this.setPos(target.x, target.y, target.z);
                for (Entity passenger : this.getPassengers()) {
                    this.positionRider(passenger);
                    passenger.setDeltaMovement(vx, vy, vz);
                }
            }
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        if (teleport || this.distanceToSqr(x, y, z) > 16.0) {
            this.setPos(x, y, z);
            this.lerpSteps = 0;
        } else {
            this.lerpX = x;
            this.lerpY = y;
            this.lerpZ = z;
            this.lerpSteps = Mth.clamp(steps, 1, 2);
        }
        this.setRot(yRot, xRot);
    }

    @Override
    public double getPassengersRidingOffset() {
        return 0.0D;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (this.level() instanceof ServerLevel serverLevel && serverLevel.isLoaded(this.anchorPos)) {
            // Pick the first clear adjacent walkable aisle spot in ship-space (never dismount outside window!)
            Direction[] order = {
                    this.facing,
                    this.facing.getClockWise(),
                    this.facing.getCounterClockWise(),
                    this.facing.getOpposite()
            };
            for (Direction dir : order) {
                BlockPos cand = this.anchorPos.relative(dir);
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
                        if (w != null) {
                            return new Vec3(w.x, w.y, w.z);
                        }
                    }
                    return new Vec3(sx, sy, sz);
                }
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
        Direction parsed = Direction.byName(tag.getString("Facing"));
        this.facing = (parsed != null && parsed.getAxis().isHorizontal()) ? parsed : Direction.NORTH;
        this.yOffset = tag.contains("YOffset") ? tag.getDouble("YOffset") : 0.24;
        this.forwardNudge = tag.contains("ForwardNudge") ? tag.getDouble("ForwardNudge") : 0.04;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("AnchorX", this.anchorPos.getX());
        tag.putInt("AnchorY", this.anchorPos.getY());
        tag.putInt("AnchorZ", this.anchorPos.getZ());
        tag.putLong("ShipId", this.shipId);
        tag.putString("Facing", this.facing.getName());
        tag.putDouble("YOffset", this.yOffset);
        tag.putDouble("ForwardNudge", this.forwardNudge);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
