package com.snowyrails.item;

import net.minecraft.world.phys.Vec3;

/** Finite server-owned ray, validated before a shot spends ammunition or durability. */
public record WeaponRay(Vec3 eye,Vec3 look,Vec3 end) {
    public static WeaponRay create(Vec3 eye,Vec3 direction,double range){
        if(!finite(eye)||!finite(direction)||!Double.isFinite(range)||range<=0)return null;
        double squared=direction.lengthSqr();
        if(!Double.isFinite(squared)||squared<=1e-12)return null;
        Vec3 look=direction.scale(1/Math.sqrt(squared));
        Vec3 end=eye.add(look.scale(range));
        return finite(look)&&finite(end)?new WeaponRay(eye,look,end):null;
    }
    private static boolean finite(Vec3 point){return point!=null&&Double.isFinite(point.x)&&Double.isFinite(point.y)&&Double.isFinite(point.z);}
}
