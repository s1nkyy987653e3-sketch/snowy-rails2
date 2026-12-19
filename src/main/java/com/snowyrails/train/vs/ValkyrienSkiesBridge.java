package com.snowyrails.train.vs;

import com.snowyrails.SnowyRailsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3dc;
import org.joml.Matrix4d;
import org.joml.Matrix4dc;
import org.joml.Quaterniond;
import org.joml.Quaterniondc;
import org.joml.Vector3d;
import org.joml.Vector3dc;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Runtime integration adapter for Valkyrien Skies 2 on Forge 1.20.1.
 * Supports both VS 2.4.x (ShipAssembler + native 60Hz EntityPhysicsListener PD rail-guidance)
 * and VS 2.3.x (ShipAssemblyKt + velocity-assisted teleport guidance), while failing gracefully
 * when Valkyrien Skies is not installed.
 */
public final class ValkyrienSkiesBridge {
    private static final int RESERVED_PHYS_LISTENER_ID = -90421;
    private static final double DEFAULT_GRAVITY = 10.0;

    // Critically damped rail-guidance gains (zeta ~= 1.0)
    private static final double KP_LATERAL = 80.0;
    private static final double KD_LATERAL = 18.0;
    private static final double KV_FORWARD = 10.0;
    private static final double KP_ROT = 64.0;
    private static final double KD_ROT = 16.0;
    private static final double MAX_LINEAR_ACCEL = 260.0;
    private static final double MAX_ANGULAR_ACCEL = 40.0;

    public record AssembledShipInfo(
            long shipId,
            int minX, int minY, int minZ,
            int maxX, int maxY, int maxZ,
            double worldCenterX, double worldCenterY, double worldCenterZ
    ) {
    }

    private static final NativeDriveState DRIVE_STATE = new NativeDriveState();
    private static final ListenerBindings LISTENER_BINDINGS = new ListenerBindings();
    private static boolean listenerFailureWarned;

    private static boolean initialized = false;
    private static boolean available = false;
    private static String detectedMode = "none";

    // Cached VS common reflection handles
    private static Method getShipObjectWorldMethod;
    private static Method getDimensionIdMethod;
    private static Method getShipManagingPosMethod;
    private static Method isBlockInShipyardDoubleMethod;
    private static Method isBlockInShipyardPosMethod;
    private static Class<?> draggingProviderInterface;
    private static Method getDraggingInfoMethod;
    private static Object vsModInstance;
    private static Object vsCoreInstance;
    private static Method getEntityPhysListenersMethod;
    private static Class<?> entityPhysListenerInterface;

    // Assembly handles (2.4 vs 2.3)
    private static Method assemble24Method;
    private static Object shipAssemblerInstance;
    private static Method deleteShip24Method;
    private static Method assemble23Method;
    private static Class<?> denseBlockPosSetClass;
    private static Method denseSetAddMethod;

    // Immutable reflection bundles are scoped by runtime class, not by whichever ship ticked first.
    private record PhysMethods(Method mass,Method moi,Method velocity,Method omega,Method transform,
                               Method fluidDrag,Method force,int forceArgs,Method torque) {}
    private static final Map<Class<?>,PhysMethods> PHYS_SHIP_BINDINGS=new ConcurrentHashMap<>();
    private static final Map<Class<?>,java.util.Optional<Method>> PHYS_LEVEL_BINDINGS=new ConcurrentHashMap<>();
    private static final NativeStartWindow START_WINDOW=new NativeStartWindow();
    private static boolean physErrorLogged = false;

    private ValkyrienSkiesBridge() {
    }

    public static void init() {
        if (initialized) {
            return;
        }
        initialized = true;

        if (!ModList.get().isLoaded("valkyrienskies")) {
            SnowyRailsMod.LOGGER.info("Valkyrien Skies 2 not detected — train will run in static preview mode.");
            available = false;
            detectedMode = "absent";
            return;
        }

        try {
            Class<?> vsUtils = Class.forName("org.valkyrienskies.mod.common.VSGameUtilsKt");
            getShipObjectWorldMethod = findMethod(vsUtils, "getShipObjectWorld", ServerLevel.class);
            if (getShipObjectWorldMethod == null) {
                getShipObjectWorldMethod = findMethod(vsUtils, "getShipObjectWorld", Level.class);
            }
            getDimensionIdMethod = findMethod(vsUtils, "getDimensionId", Level.class);
            getShipManagingPosMethod = findMethod(vsUtils, "getLoadedShipManagingPos", Level.class, net.minecraft.core.Vec3i.class);
            if (getShipManagingPosMethod == null) {
                getShipManagingPosMethod = findMethod(vsUtils, "getShipManagingPos", Level.class, net.minecraft.core.Vec3i.class);
            }
            isBlockInShipyardDoubleMethod = findMethod(vsUtils, "isBlockInShipyard", Level.class, double.class, double.class, double.class);
            isBlockInShipyardPosMethod = findMethod(vsUtils, "isBlockInShipyard", Level.class, BlockPos.class);
            try {
                draggingProviderInterface = Class.forName("org.valkyrienskies.mod.common.util.IEntityDraggingInformationProvider");
                getDraggingInfoMethod = findNoArgMethod(draggingProviderInterface, "getDraggingInformation");
            } catch (ClassNotFoundException ignored) {
            }

            Class<?> vsModClass = Class.forName("org.valkyrienskies.mod.common.ValkyrienSkiesMod");
            Field instField = vsModClass.getField("INSTANCE");
            vsModInstance = instField.get(null);

            Method getVsCore = findNoArgMethod(vsModClass, "getVsCore");
            if (getVsCore != null) {
                vsCoreInstance = getVsCore.invoke(vsModInstance);
            }

            // Detect VS 2.4.x ShipAssembler
            try {
                Class<?> assemblerCls = Class.forName("org.valkyrienskies.mod.common.assembly.ShipAssembler");
                shipAssemblerInstance = assemblerCls.getField("INSTANCE").get(null);
                assemble24Method = findMethodByNameAndArity(assemblerCls, "assembleToShip", 3);
                deleteShip24Method = findMethodByNameAndArity(assemblerCls, "deleteShip", 4);
                getEntityPhysListenersMethod = findNoArgMethod(vsModClass, "getEntityPhysListeners");
                entityPhysListenerInterface = Class.forName("org.valkyrienskies.mod.api.EntityPhysicsListener");
                detectedMode = "VS 2.4.x (60Hz Physics)";
            } catch (ClassNotFoundException ignored) {
                // Try VS 2.3.x ShipAssemblyKt
                Class<?> assembly23Cls = Class.forName("org.valkyrienskies.mod.common.assembly.ShipAssemblyKt");
                denseBlockPosSetClass = Class.forName("org.valkyrienskies.core.util.datastructures.DenseBlockPosSet");
                denseSetAddMethod = findMethodByNameAndArity(denseBlockPosSetClass, "add", 3);
                assemble23Method = findMethodByNameAndArity(assembly23Cls, "createNewShipWithBlocks", 3);
                detectedMode = "VS 2.3.x (Compat)";
            }

            available = getShipObjectWorldMethod != null && getDimensionIdMethod != null
                    && (assemble24Method != null || assemble23Method != null);

            String version = ModList.get().getModContainerById("valkyrienskies")
                    .map(c -> c.getModInfo().getVersion().toString())
                    .orElse("unknown");
            SnowyRailsMod.LOGGER.info("Valkyrien Skies 2 bridge ready: available={}, version={}, mode={}",
                    available, version, detectedMode);
        } catch (Throwable t) {
            available = false;
            detectedMode = "error";
            SnowyRailsMod.LOGGER.error("Failed to initialize Valkyrien Skies 2 bridge — falling back to static mode.", t);
        }
    }

    public static boolean isAvailable() {
        return available;
    }

    public static String getDetectedMode() {
        return detectedMode;
    }

    public static boolean isNativePhysTickActive(ServerLevel level,long shipId) {
        String dimId=getDimensionId(level);
        return dimId!=null&&DRIVE_STATE.active(dimId,shipId,System.nanoTime());
    }

    public static void ensurePhysListenerRegistered(ServerLevel level) {
        if (!available || getEntityPhysListenersMethod == null || entityPhysListenerInterface == null) {
            return;
        }
        try {
            String dimId = getDimensionId(level);
            if (dimId == null) {
                return;
            }
            @SuppressWarnings("unchecked")
            ConcurrentHashMap<String, ConcurrentHashMap<Integer, Object>> allListeners =
                    (ConcurrentHashMap<String, ConcurrentHashMap<Integer, Object>>) getEntityPhysListenersMethod.invoke(vsModInstance);

            var registry=allListeners.computeIfAbsent(dimId, k -> new ConcurrentHashMap<>());
            boolean installed=LISTENER_BINDINGS.ensure(dimId,registry,RESERVED_PHYS_LISTENER_ID,()-> {
            final String[] holderDim = {dimId};
            return Proxy.newProxyInstance(
                    entityPhysListenerInterface.getClassLoader(),
                    new Class<?>[]{entityPhysListenerInterface},
                    (p, method, args) -> {
                        String name = method.getName();
                        if ("physTick".equals(name) && args != null && args.length >= 1) {
                            if(dimId.equals(holderDim[0])&&LISTENER_BINDINGS.isCurrent(dimId,registry,RESERVED_PHYS_LISTENER_ID,p))
                                onPhysicsTick(holderDim[0], args[0]);
                            return null;
                        }
                        if ("getDimension".equals(name)) {
                            return holderDim[0];
                        }
                        if ("setDimension".equals(name) && args != null && args.length == 1 && args[0] instanceof String s) {
                            holderDim[0] = s;
                            return null;
                        }
                        if ("toString".equals(name)) {
                            return "SnowyRailsTrainPhysListener[" + holderDim[0] + "]";
                        }
                        if ("hashCode".equals(name)) {
                            return System.identityHashCode(p);
                        }
                        if ("equals".equals(name)) {
                            return args != null && args.length == 1 && p == args[0];
                        }
                        return null;
                    }
            );
            });
            listenerFailureWarned=false;
            if(installed){
                DRIVE_STATE.clear(dimId); // A new registry/listener must earn health using a new server command.
                START_WINDOW.clear(dimId);
                SnowyRailsMod.LOGGER.info("Registered 60Hz Valkyrien Skies train physics controller for {}", dimId);
            }
        } catch (Throwable t) {
            if(!listenerFailureWarned)SnowyRailsMod.LOGGER.warn("Could not register VS 2.4 EntityPhysicsListener (will retry, using fallback drive): {}", t.toString());
            listenerFailureWarned=true;
        }
    }

    public static void updatePhysTarget(ServerLevel level, long shipId, boolean moving, double railX, double railY, double targetVelZ) {
        if (!available) {
            return;
        }
        String dimId = getDimensionId(level);
        if (dimId == null) {
            return;
        }
        if(!moving||DRIVE_STATE.resumesAfterServerGap(dimId,shipId,System.nanoTime()))START_WINDOW.clear(dimId); // Acknowledged server gaps and explicit stops rearm one bounded start attempt.
        DRIVE_STATE.publish(dimId,shipId,moving,railX,railY,targetVelZ);
    }

    public static boolean awaitingNativeStart(ServerLevel level,long shipId){
        String dimension=getDimensionId(level);
        return available&&dimension!=null&&LISTENER_BINDINGS.hasCurrent(dimension)
                &&START_WINDOW.waiting(dimension,shipId,System.nanoTime());
    }

    // Cleanup must remain usable after availability is lost; the cached dimension resolver
    // can still identify the owned state. getDimensionId fails closed if no resolver exists.
    public static void clearPhysTarget(ServerLevel level) {
        String dimId=getDimensionId(level);
        if(dimId!=null)DRIVE_STATE.clear(dimId);
    }

    /** Level/server disposal must release the old registry, not just stop its current target. */
    public static void releaseLevel(ServerLevel level) {
        String dimId=getDimensionId(level);
        if(dimId!=null){DRIVE_STATE.clear(dimId);START_WINDOW.clear(dimId);LISTENER_BINDINGS.release(dimId);}
    }
    public static void resetRuntimeState() {
        LISTENER_BINDINGS.clear();
        DRIVE_STATE.clear();START_WINDOW.clear();
        PHYS_SHIP_BINDINGS.clear();PHYS_LEVEL_BINDINGS.clear();
        physErrorLogged=false;
        listenerFailureWarned=false;
    }

    private static void onPhysicsTick(String dimId, Object physLevel) {
        var target = DRIVE_STATE.target(dimId);
        if (target == null || !target.moving() || target.shipId() < 0L || !DRIVE_STATE.isCurrent(dimId,target)) {
            return;
        }

        boolean success=false;
        try {
            Method lookup=PHYS_LEVEL_BINDINGS.computeIfAbsent(physLevel.getClass(),
                    cls->java.util.Optional.ofNullable(findMethodByNameAndArity(cls,"getShipById",1))).orElse(null);
            if(lookup==null)return;
            Object physShip=lookup.invoke(physLevel,target.shipId());
            if(physShip==null)return;
            PhysMethods methods=PHYS_SHIP_BINDINGS.computeIfAbsent(physShip.getClass(),ValkyrienSkiesBridge::bindPhysShipHandles);
            if(methods.mass()==null||methods.velocity()==null||methods.transform()==null||methods.force()==null)return;
            if(methods.fluidDrag()!=null)methods.fluidDrag().invoke(physShip,false);

            double mass = ((Number) methods.mass().invoke(physShip)).doubleValue();
            if (mass <= 0.0 || !Double.isFinite(mass)) {
                return;
            }

            Vector3dc vel = (Vector3dc) methods.velocity().invoke(physShip);
            Object transform = methods.transform().invoke(physShip);
            Vector3dc pos = (Vector3dc) transform.getClass().getMethod("getPositionInWorld").invoke(transform);
            Quaterniondc rot = (Quaterniondc) transform.getClass().getMethod("getShipToWorldRotation").invoke(transform);

            if(!finiteVector(pos)||!finiteVector(vel)||!Double.isFinite(rot.x())||!Double.isFinite(rot.y())
                    ||!Double.isFinite(rot.z())||!Double.isFinite(rot.w()))return;
            double gravity = readGravity(physLevel);

            double ax = clamp(KP_LATERAL * (target.railX() - pos.x()) - KD_LATERAL * vel.x(), -MAX_LINEAR_ACCEL, MAX_LINEAR_ACCEL);
            double ay = gravity + clamp(KP_LATERAL * (target.railY() - pos.y()) - KD_LATERAL * vel.y(), -MAX_LINEAR_ACCEL, MAX_LINEAR_ACCEL);
            double az = clamp(KV_FORWARD * (target.targetVelZ() - vel.z()), -140.0, 140.0);

            Vector3d force = new Vector3d(mass * ax, mass * ay, mass * az);
            if(!Double.isFinite(force.x)||!Double.isFinite(force.y)||!Double.isFinite(force.z))return;
            if(!DRIVE_STATE.isCurrent(dimId,target))return;
            if (methods.forceArgs() == 1) {
                methods.force().invoke(physShip, force);
            } else {
                methods.force().invoke(physShip, force, null);
            }

            // Lock rotation strictly level & aligned with world rails (+Z)
            if (methods.torque() != null && methods.omega() != null && methods.moi() != null) {
                Vector3dc omega = (Vector3dc) methods.omega().invoke(physShip);
                Matrix3dc moi = (Matrix3dc) methods.moi().invoke(physShip);
                if(!finiteVector(omega))return;

                double sign = rot.w() < 0.0 ? -1.0 : 1.0;
                double ex = 2.0 * rot.x() * sign;
                double ey = 2.0 * rot.y() * sign;
                double ez = 2.0 * rot.z() * sign;

                Vector3d alpha = new Vector3d(
                        clamp(-KP_ROT * ex - KD_ROT * omega.x(), -MAX_ANGULAR_ACCEL, MAX_ANGULAR_ACCEL),
                        clamp(-KP_ROT * ey - KD_ROT * omega.y(), -MAX_ANGULAR_ACCEL, MAX_ANGULAR_ACCEL),
                        clamp(-KP_ROT * ez - KD_ROT * omega.z(), -MAX_ANGULAR_ACCEL, MAX_ANGULAR_ACCEL)
                );
                Vector3d torque = moi.transform(alpha, new Vector3d());
                if(!Double.isFinite(torque.x)||!Double.isFinite(torque.y)||!Double.isFinite(torque.z))return;
                if(!DRIVE_STATE.isCurrent(dimId,target))return;
                methods.torque().invoke(physShip, torque);
            }
            success=true;
        } catch (Throwable t) {
            if (!physErrorLogged) {
                physErrorLogged = true;
                SnowyRailsMod.LOGGER.error("VS2 60Hz train physTick error (fallback drive will assist):", t);
            }
        } finally {
            if(success)DRIVE_STATE.applied(dimId,target,System.nanoTime());
            else DRIVE_STATE.failed(dimId,target);
        }
    }

    private static boolean finiteVector(Vector3dc value) {
        return value!=null&&Double.isFinite(value.x())&&Double.isFinite(value.y())&&Double.isFinite(value.z());
    }

    private static PhysMethods bindPhysShipHandles(Class<?> cls) {
        Method mass = findNoArgMethod(cls, "getMass");
        if (mass == null) {
            mass = findNoArgMethod(cls, "get_inertia");
        }
        Method moi = findNoArgMethod(cls, "getMomentOfInertia");
        Method velocity = findNoArgMethod(cls, "getVelocity");
        Method omega = findNoArgMethod(cls, "getAngularVelocity");
        if (omega == null) {
            omega = findNoArgMethod(cls, "getOmega");
        }
        Method transform = findNoArgMethod(cls, "getTransform");
        Method fluidDrag = findMethodByNameAndArity(cls, "setDoFluidDrag", 1);

        Method force = findMethodByNameAndArity(cls, "applyWorldForce", 1);
        int forceArgs = 1;
        if (force == null) {
            force = findMethodByNameAndArity(cls, "applyWorldForceToBodyPos", 1);
        }
        if (force == null) {
            force = findMethodByNameAndArity(cls, "applyInvariantForce", 1);
        }
        if (force == null) {
            force = findMethodByNameAndArity(cls, "applyWorldForce", 2);
            forceArgs = 2;
        }

        Method torque = findMethodByNameAndArity(cls, "applyWorldTorque", 1);
        if (torque == null) {
            torque = findMethodByNameAndArity(cls, "applyInvariantTorque", 1);
        }

        SnowyRailsMod.LOGGER.info("Bound VS2 PhysShip handles: mass={}, vel={}, omega={}, moi={}, force={}({}), torque={}",
                mass != null, velocity != null, omega != null, moi != null,
                force != null ? force.getName() : "null", forceArgs,
                torque != null ? torque.getName() : "null");
        return new PhysMethods(mass,moi,velocity,omega,transform,fluidDrag,force,forceArgs,torque);
    }

    private static double readGravity(Object physLevel) {
        try {
            Method aeroM = findNoArgMethod(physLevel.getClass(), "getAerodynamicUtils");
            Method dimM = findNoArgMethod(physLevel.getClass(), "getDimension");
            if (aeroM != null && dimM != null) {
                Object aero = aeroM.invoke(physLevel);
                Object dim = dimM.invoke(physLevel);
                Method getAtmo = findMethodByNameAndArity(aero.getClass(), "getAtmosphereForDimension", 1);
                if (getAtmo != null) {
                    Object triple = getAtmo.invoke(aero, dim);
                    Method getThird = findNoArgMethod(triple.getClass(), "getThird");
                    if (getThird != null) {
                        double g = ((Number) getThird.invoke(triple)).doubleValue();
                        if (Double.isFinite(g) && g >= 0.0 && g <= 100.0) {
                            return g;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return DEFAULT_GRAVITY;
    }

    @Nullable
    public static AssembledShipInfo assembleTrain(ServerLevel level, BlockPos centerBlock, Set<BlockPos> blocks) {
        if (!available || blocks.isEmpty()) {
            return null;
        }
        try {
            Object ship;
            if (assemble24Method != null) {
                ship = assemble24Method.invoke(shipAssemblerInstance, level, blocks, 1.0);
            } else if (assemble23Method != null) {
                Object denseSet = denseBlockPosSetClass.getDeclaredConstructor().newInstance();
                for (BlockPos p : blocks) {
                    denseSetAddMethod.invoke(denseSet, p.getX(), p.getY(), p.getZ());
                }
                ship = assemble23Method.invoke(null, centerBlock, denseSet, level);
            } else {
                return null;
            }
            if (ship == null) {
                return null;
            }

            long shipId = ((Number) ship.getClass().getMethod("getId").invoke(ship)).longValue();

            // Give the train a recognizable VS slug
            Method setSlug = findMethodByNameAndArity(ship.getClass(), "setSlug", 1);
            if (setSlug != null) {
                try {
                    setSlug.invoke(ship, "snowyrails_train");
                } catch (Throwable ignored) {
                }
            }

            // Start parked & locked static so there is zero drift on spawn
            setShipStaticObject(ship, true);

            Object aabb = ship.getClass().getMethod("getShipAABB").invoke(ship);
            int minX = ((Number) aabb.getClass().getMethod("minX").invoke(aabb)).intValue();
            int minY = ((Number) aabb.getClass().getMethod("minY").invoke(aabb)).intValue();
            int minZ = ((Number) aabb.getClass().getMethod("minZ").invoke(aabb)).intValue();
            int maxX = ((Number) aabb.getClass().getMethod("maxX").invoke(aabb)).intValue();
            int maxY = ((Number) aabb.getClass().getMethod("maxY").invoke(aabb)).intValue();
            int maxZ = ((Number) aabb.getClass().getMethod("maxZ").invoke(aabb)).intValue();

            Object transform = ship.getClass().getMethod("getTransform").invoke(ship);
            Vector3dc worldPos = (Vector3dc) transform.getClass().getMethod("getPositionInWorld").invoke(transform);

            ensurePhysListenerRegistered(level);

            SnowyRailsMod.LOGGER.info(
                    "Assembled Snowy Rails train shipId={}, shipAABB=[({},{},{})..({},{},{})], worldPos=({},{},{})",
                    shipId, minX, minY, minZ, maxX, maxY, maxZ,
                    String.format("%.2f", worldPos.x()),
                    String.format("%.2f", worldPos.y()),
                    String.format("%.2f", worldPos.z())
            );
            return new AssembledShipInfo(
                    shipId, minX, minY, minZ, maxX, maxY, maxZ,
                    worldPos.x(), worldPos.y(), worldPos.z()
            );
        } catch (Throwable t) {
            SnowyRailsMod.LOGGER.error("Failed to assemble Valkyrien Skies 2 train ship!", t);
            return null;
        }
    }

    @Nullable
    public static Object getShipById(ServerLevel level, long shipId) {
        if (!available || shipId < 0L) {
            return null;
        }
        try {
            Object shipWorld = getShipObjectWorldMethod.invoke(null, level);
            if (shipWorld == null) {
                return null;
            }
            Method getLoaded = findNoArgMethod(shipWorld.getClass(), "getLoadedShips");
            if (getLoaded != null) {
                Object loaded = getLoaded.invoke(shipWorld);
                Method byId = findMethodByNameAndArity(loaded.getClass(), "getById", 1);
                if (byId != null) {
                    Object found = byId.invoke(loaded, shipId);
                    if (found != null) {
                        return found;
                    }
                }
            }
            Method getAll = findNoArgMethod(shipWorld.getClass(), "getAllShips");
            if (getAll != null) {
                Object all = getAll.invoke(shipWorld);
                Method byId = findMethodByNameAndArity(all.getClass(), "getById", 1);
                if (byId != null) {
                    return byId.invoke(all, shipId);
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    /** True only after the current loaded ship accepted setStatic; a missing ship is not a successful park. */
    public static boolean setShipStatic(ServerLevel level, long shipId, boolean isStatic) {
        Object ship = getShipById(level, shipId);
        return ship!=null&&setShipStaticObject(ship,isStatic);
    }

    private static boolean setShipStaticObject(Object ship, boolean isStatic) {
        try {
            // VS setters may wake/rebuild rigid-body state. Do not reapply an unchanged
            // dynamic/static mode on every 20 Hz drive tick (physics runs independently).
            Method getter=findMethodByNameAndArity(ship.getClass(),"isStatic",0);
            if(getter==null)getter=findMethodByNameAndArity(ship.getClass(),"getStatic",0);
            if(getter!=null&&getter.invoke(ship) instanceof Boolean current&&current==isStatic)return true;
            Method m = findMethodByNameAndArity(ship.getClass(), "setStatic", 1);
            if (m != null) {
                m.invoke(ship, isStatic);
                return true;
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    @Nullable
    public static Vector3d getShipWorldPosition(ServerLevel level, long shipId) {
        Object ship = getShipById(level, shipId);
        if (ship == null) {
            return null;
        }
        try {
            Object transform = ship.getClass().getMethod("getTransform").invoke(ship);
            Vector3dc p = (Vector3dc) transform.getClass().getMethod("getPositionInWorld").invoke(transform);
            return new Vector3d(p.x(), p.y(), p.z());
        } catch (Throwable ignored) {
            return null;
        }
    }

    @Nullable
    public static Vector3d getShipVelocity(ServerLevel level, long shipId) {
        Object ship = getShipById(level, shipId);
        if (ship == null) {
            return null;
        }
        try {
            Method m = findNoArgMethod(ship.getClass(), "getVelocity");
            if (m != null) {
                Vector3dc v = (Vector3dc) m.invoke(ship);
                return new Vector3d(v.x(), v.y(), v.z());
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    @Nullable
    public static Vector3d worldToShip(ServerLevel level, long shipId, double wx, double wy, double wz) {
        Object ship = getShipById(level, shipId);
        if (ship == null) {
            return null;
        }
        try {
            Object transform = ship.getClass().getMethod("getTransform").invoke(ship);
            Matrix4dc mat = (Matrix4dc) transform.getClass().getMethod("getWorldToShip").invoke(transform);
            return mat.transformPosition(new Vector3d(wx, wy, wz));
        } catch (Throwable ignored) {
            return null;
        }
    }

    @Nullable
    public static Vector3d shipToWorld(ServerLevel level, long shipId, double sx, double sy, double sz) {
        Object ship = getShipById(level, shipId);
        if (ship == null) {
            return null;
        }
        try {
            Object transform = ship.getClass().getMethod("getTransform").invoke(ship);
            Matrix4dc mat = (Matrix4dc) transform.getClass().getMethod("getShipToWorld").invoke(transform);
            return mat.transformPosition(new Vector3d(sx, sy, sz));
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** The same interpolated transform must be used in both directions for client audio. */
    @Nullable
    private static Matrix4dc shipToWorldMatrix(Level level, BlockPos shipyardPos) {
        if (!available || level == null || getShipManagingPosMethod == null) return null;
        try {
            Object ship = getShipManagingPosMethod.invoke(null, level, shipyardPos);
            if (ship == null) return null;
            Object transform = null;
            if (level.isClientSide) {
                try {
                    transform = ship.getClass().getMethod("getRenderTransform").invoke(ship);
                } catch (NoSuchMethodException ignored) {
                }
            }
            if (transform == null) transform = ship.getClass().getMethod("getTransform").invoke(ship);
            return transform == null ? null
                    : (Matrix4dc) transform.getClass().getMethod("getShipToWorld").invoke(transform);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Presence of the transform is authoritative; attaching particles must not depend on reflective ship-id access. */
    @Nullable public static Matrix4dc particleTransform(Level level,BlockPos source){return shipToWorldMatrix(level,source);}

    /** Convert a point in a shipyard (including a mounted camera) to live world space. */
    public static Vector3d positionToWorld(Level level, double x, double y, double z) {
        Vector3d point = new Vector3d(x, y, z);
        Matrix4dc matrix = shipToWorldMatrix(level, BlockPos.containing(x, y, z));
        return matrix == null ? point : matrix.transformPosition(point);
    }

    /** Converts the radio's acoustic centre into live, interpolated world space. */
    public static Vector3d blockCenterToWorld(Level level, BlockPos pos) {
        return positionToWorld(level, pos.getX() + 0.5, pos.getY() + 0.35, pos.getZ() + 0.5);
    }

    /**
     * Express a world-space listener in the source block's shipyard coordinates.
     * Null means the source is not on a loaded VS2 ship (or VS2 is absent).
     */
    @Nullable
    public static Vector3d worldToShipForBlock(Level level, BlockPos sourcePos, double x, double y, double z) {
        Matrix4dc matrix = shipToWorldMatrix(level, sourcePos);
        return matrix == null ? null : new Matrix4d(matrix).invert().transformPosition(new Vector3d(x, y, z));
    }

    /**
     * Explicitly pairs an EntityType with VS2's DefaultShipyardEntityHandler so seats live natively
     * in shipyard coordinates on both VS 2.4.x and VS 2.3.x (smooth 60Hz+ renderTransform mounting).
     */
    public static void registerShipyardEntityHandler(net.minecraft.world.entity.EntityType<?> entityType) {
        if (!available || entityType == null) {
            return;
        }
        try {
            Class<?> mgrCls = Class.forName("org.valkyrienskies.mod.common.entity.handling.VSEntityManager");
            Object mgr = mgrCls.getField("INSTANCE").get(null);
            Class<?> handlerCls = Class.forName("org.valkyrienskies.mod.common.entity.handling.DefaultShipyardEntityHandler");
            Object handler = handlerCls.getField("INSTANCE").get(null);
            Method pair = findMethodByNameAndArity(mgrCls, "pair", 2);
            if (pair != null) {
                pair.invoke(mgr, entityType, handler);
                SnowyRailsMod.LOGGER.info("Paired {} with VS2 DefaultShipyardEntityHandler", entityType);
            }
        } catch (Throwable t) {
            SnowyRailsMod.LOGGER.debug("VS2 VSEntityManager.pair skipped (heuristic still active): {}", t.toString());
        }
    }

    /**
     * Returns true when the given BlockPos lies inside Valkyrien Skies 2's shipyard region.
     */
    public static boolean isBlockInShipyard(Level level, BlockPos pos) {
        if (!available || level == null || pos == null) {
            return false;
        }
        try {
            if (isBlockInShipyardPosMethod != null) {
                return Boolean.TRUE.equals(isBlockInShipyardPosMethod.invoke(null, level, pos));
            }
            if (isBlockInShipyardDoubleMethod != null) {
                return Boolean.TRUE.equals(isBlockInShipyardDoubleMethod.invoke(
                        null, level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
            }
        } catch (Throwable ignored) {
        }
        return getShipIdManagingPos(level, pos) >= 0L;
    }

    /**
     * Returns true when the given coordinates lie inside Valkyrien Skies 2's shipyard region.
     */
    public static boolean isPosInShipyard(Level level, double x, double y, double z) {
        if (!available || level == null) {
            return false;
        }
        try {
            if (isBlockInShipyardDoubleMethod != null) {
                return Boolean.TRUE.equals(isBlockInShipyardDoubleMethod.invoke(null, level, x, y, z));
            }
        } catch (Throwable ignored) {
        }
        return isBlockInShipyard(level, BlockPos.containing(x, y, z));
    }

    /**
     * Clears stale VS2 ship-dragging metadata from an entity (e.g. after seat dismount, train removal,
     * or teleport) so MixinServerEntity cannot keep broadcasting a frozen PacketEntityShipMotion position.
     */
    public static void clearEntityDragState(net.minecraft.world.entity.Entity entity) {
        if (!available || entity == null || draggingProviderInterface == null || getDraggingInfoMethod == null) {
            return;
        }
        if (!draggingProviderInterface.isInstance(entity)) {
            return;
        }
        try {
            Object info = getDraggingInfoMethod.invoke(entity);
            if (info == null) {
                return;
            }
            Class<?> cls = info.getClass();
            invokeIfPresent(cls, info, "setLastShipStoodOn", new Object[]{null});
            invokeIfPresent(cls, info, "setLastShipStoodOnServerWriteOnly", new Object[]{null});
            invokeIfPresent(cls, info, "setServerRelativePlayerPosition", new Object[]{null});
            invokeIfPresent(cls, info, "setServerRelativePlayerYaw", new Object[]{null});
            invokeIfPresent(cls, info, "setMountedToEntity", new Object[]{Boolean.FALSE});
            invokeIfPresent(cls, info, "setTicksSinceStoodOnShip", new Object[]{999});
        } catch (Throwable ignored) {
        }
    }

    /**
     * Returns the VS2 ship ID currently dragging the entity, or -1 if none.
     */
    public static long getDraggedShipId(net.minecraft.world.entity.Entity entity) {
        if (!available || entity == null || draggingProviderInterface == null || getDraggingInfoMethod == null) {
            return -1L;
        }
        if (!draggingProviderInterface.isInstance(entity)) {
            return -1L;
        }
        try {
            Object info = getDraggingInfoMethod.invoke(entity);
            if (info == null) {
                return -1L;
            }
            Method getter = findNoArgMethod(info.getClass(), "getLastShipStoodOn");
            if (getter != null) {
                Object val = getter.invoke(info);
                if (val instanceof Number n) {
                    return n.longValue();
                }
            }
        } catch (Throwable ignored) {
        }
        return -1L;
    }

    private static void invokeIfPresent(Class<?> cls, Object target, String methodName, Object[] args) {
        Method m = findMethodByNameAndArity(cls, methodName, args.length);
        if (m != null) {
            try {
                m.invoke(target, args);
            } catch (Throwable ignored) {
            }
        }
    }

    /**
     * Returns the VS2 shipId managing the given shipyard BlockPos, or -1 if the position is in normal world space.
     */
    public static long getShipIdManagingPos(Level level, BlockPos pos) {
        if (!available || getShipManagingPosMethod == null) {
            return -1L;
        }
        try {
            Object ship = getShipManagingPosMethod.invoke(null, level, pos);
            if (ship != null) {
                return ((Number) ship.getClass().getMethod("getId").invoke(ship)).longValue();
            }
        } catch (Throwable ignored) {
        }
        return -1L;
    }

    /**
     * Teleports/aligns a ship with velocity (used for emergency drift correction, exact stopping,
     * and VS 2.3 fallback driving when 60Hz EntityPhysicsListener is unavailable).
     */
    public static boolean teleportShip(ServerLevel level, long shipId, double x, double y, double z, double vx, double vy, double vz) {
        if (!available || vsCoreInstance == null || !Double.isFinite(x)||!Double.isFinite(y)||!Double.isFinite(z)
                ||!Double.isFinite(vx)||!Double.isFinite(vy)||!Double.isFinite(vz))return false;
        Object ship = getShipById(level, shipId);
        if (ship == null)return false;
        try {
            Object shipWorld = getShipObjectWorldMethod.invoke(null, level);
            String dimId = getDimensionId(level);
            if(shipWorld==null||dimId==null||dimId.isBlank())return false;
            Object[] six={new Vector3d(x,y,z),new Quaterniond(),new Vector3d(vx,vy,vz),new Vector3d(),dimId,null};
            Object[] five=java.util.Arrays.copyOf(six,5);
            Object teleportData=null;
            // Select compatible signatures, not the first same-arity overload returned by reflection.
            for(Object[] args:new Object[][]{six,five}){
                for(Method factory:matchingMethods(vsCoreInstance.getClass(),"newShipTeleportData",args)){
                    try{teleportData=factory.invoke(vsCoreInstance,args);}catch(ReflectiveOperationException ignored){}
                    if(teleportData!=null)break;
                }
                if(teleportData!=null)break;
            }
            // Legacy constructor path is optional; an unsupported runtime remains an explicit failure.
            if(teleportData==null){
                try{
                    Class<?> impl=Class.forName("org.valkyrienskies.core.impl.game.ShipTeleportDataImpl");
                    for(Object[] args:new Object[][]{six,five}){
                        for(Constructor<?> constructor:impl.getConstructors()){
                            if(!accepts(constructor.getParameterTypes(),args))continue;
                            try{teleportData=constructor.newInstance(args);}catch(ReflectiveOperationException ignored){}
                            if(teleportData!=null)break;
                        }
                        if(teleportData!=null)break;
                    }
                }catch(ClassNotFoundException ignored){}
            }
            if(teleportData==null)return false;
            Object[] args={shipWorld,ship,teleportData};
            var teleports=matchingMethods(vsCoreInstance.getClass(),"teleportShip",args);
            if(teleports.isEmpty())return false;
            // Never retry another teleport after invocation: an exception can occur after an external side effect.
            Object result=teleports.get(0).invoke(vsCoreInstance,args);
            return !Boolean.FALSE.equals(result);
        }catch(Throwable t){
            SnowyRailsMod.LOGGER.debug("VS2 teleportShip skipped: {}",t.toString());
            return false;
        }
    }

    private static boolean accepts(Class<?>[] parameters,Object[] args){
        if(parameters.length!=args.length)return false;
        for(int i=0;i<args.length;i++){
            if(args[i]==null){if(parameters[i].isPrimitive())return false;}
            else if(!parameters[i].isInstance(args[i]))return false;
        }
        return true;
    }

    private static java.util.List<Method> matchingMethods(Class<?> type,String name,Object[] args){
        return java.util.Arrays.stream(type.getMethods())
                .filter(method->method.getName().equals(name)&&accepts(method.getParameterTypes(),args))
                .sorted(java.util.Comparator.<Method>comparingInt(method->{
                    int score=0;Class<?>[] parameters=method.getParameterTypes();
                    for(int i=0;i<args.length;i++)if(args[i]!=null&&parameters[i]!=args[i].getClass())
                        score+=parameters[i]==Object.class?100:1;
                    return score;
                }).thenComparing(Method::toGenericString)).toList();
    }

    /** API acknowledgement, not a cross-thread deletion-completion guarantee. Never retry after invocation. */
    public static boolean deleteShip(ServerLevel level, long shipId) {
        clearPhysTarget(level);
        if(!available||shipId<0)return false;
        Object ship=getShipById(level,shipId);
        if(ship==null)return false; // Missing/unloaded/failed lookup must not erase the saved identity.
        try{
            Object result;
            if(deleteShip24Method!=null&&shipAssemblerInstance!=null){
                result=deleteShip24Method.invoke(shipAssemblerInstance,level,ship,true,false);
            }else{
                Object world=getShipObjectWorldMethod.invoke(null,level);
                if(world==null)return false;
                var methods=matchingMethods(world.getClass(),"deleteShip",new Object[]{ship});
                if(methods.isEmpty())return false;
                result=methods.get(0).invoke(world,ship);
            }
            return !Boolean.FALSE.equals(result);
        }catch(Throwable failure){
            SnowyRailsMod.LOGGER.warn("Failed to delete VS2 ship {}: {}",shipId,failure.toString());
            return false;
        }
    }

    @Nullable
    private static String getDimensionId(Level level) {
        try {
            return (String) getDimensionIdMethod.invoke(null, level);
        } catch (Throwable ignored) {
            return null;
        }
    }

    @Nullable
    private static Method findMethod(Class<?> cls, String name, Class<?>... params) {
        try {
            return cls.getMethod(name, params);
        } catch (NoSuchMethodException ignored) {
            return null;
        }
    }

    @Nullable
    private static Method findNoArgMethod(Class<?> cls, String name) {
        for (Method m : cls.getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == 0) {
                return m;
            }
        }
        return null;
    }

    @Nullable
    private static Method findMethodByNameAndArity(Class<?> cls, String name, int arity) {
        for (Method m : cls.getMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == arity) {
                return m;
            }
        }
        return null;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
