package com.snowyrails.train;

import com.snowyrails.train.vs.ValkyrienSkiesBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Loaded-only, finite reach in world space or shipyard seat space. Never loads a chunk. */
public final class ShipInteractionReach {
    private ShipInteractionReach() {}

    public static boolean within(Vec3 eye, Vec3 point, double maxDistanceSquared) {
        if (!finite(eye) || !finite(point) || !Double.isFinite(maxDistanceSquared) || maxDistanceSquared < 0) return false;
        double distance = eye.distanceToSqr(point);
        return Double.isFinite(distance) && distance <= maxDistanceSquared;
    }

    private static boolean finite(Vec3 point) {
        return point != null && Double.isFinite(point.x) && Double.isFinite(point.y) && Double.isFinite(point.z);
    }

    public static boolean canReach(Player player, Level level, BlockPos pos, double localHeight, double maxDistanceSquared) {
        if (player==null||level==null||pos==null||!Double.isFinite(localHeight)
                ||!Double.isFinite(maxDistanceSquared)||maxDistanceSquared<0
                ||player.level()!=level||player.isRemoved()||!level.isLoaded(pos))return false;
        Vec3 eye = player.getEyePosition();
        Vec3 direct = new Vec3(pos.getX() + .5, pos.getY() + localHeight, pos.getZ() + .5);
        if (within(eye, direct, maxDistanceSquared)) return true;
        var world = ValkyrienSkiesBridge.positionToWorld(level,direct.x,direct.y,direct.z);
        return world != null && within(eye, new Vec3(world.x, world.y, world.z), maxDistanceSquared);
    }
}
