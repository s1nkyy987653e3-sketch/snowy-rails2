package com.snowyrails.train;
import org.joml.Vector3d;
import org.joml.Vector3dc;
/** Position-only attachment: no speed prediction, cumulative velocity or wall-clock assumptions. */
public final class ParticleAdvection {
    private ParticleAdvection(){}
    public static Vector3d carry(Vector3dc point,Vector3dc previousAnchor,Vector3dc currentAnchor){
        return new Vector3d(point).add(currentAnchor).sub(previousAnchor);
    }
}
