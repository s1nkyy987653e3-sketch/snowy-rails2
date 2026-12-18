package com.snowyrails.weapon;

/** Pure bounded impulse accumulator; consumed once per client tick, never per rendered frame. */
public final class WeaponRecoil {
    private float pending;
    public void shot(float degrees,boolean aiming){
        if(!Float.isFinite(degrees))return;
        pending=Math.min(8.0F,pending+Math.max(0,Math.min(4.0F,degrees))*(aiming?.75F:1.0F));
    }
    public float tick(){
        if(pending<=.001F){float rest=pending;pending=0;return rest;}
        float step=pending*.65F;pending-=step;return step;
    }
    public void reset(){pending=0;}
    public static float raisedPitch(float pitch,float impulse){return Math.max(-90,Math.min(90,pitch-impulse));}
}
