package com.snowyrails.cold;
import com.snowyrails.SnowyRailsMod;
import com.snowyrails.network.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.Map;
import java.util.WeakHashMap;
/** Fixed six-second window, one-minute persisted cooldown. All rhythm/rate/reward decisions are server-owned. */
@Mod.EventBusSubscriber(modid=SnowyRailsMod.MOD_ID)
public final class WarmingExercise {
    private static final Map<ServerPlayer,Session> ACTIVE=new WeakHashMap<>();
    public static final class Session {
        public final long expires;public int score;private long last;private int expected=1;
        public Session(long now){expires=now+120;last=now-4;}
        public boolean tap(int action,long now){
            if(now>=expires||now-last<4||action!=expected)return false;
            last=now;score++;expected=expected==1?2:1;return true;
        }
    }
    private WarmingExercise(){}
    public static boolean pending(ServerPlayer p){
        var s=ACTIVE.get(p);if(s==null)return false;
        if(!p.isAlive()||PlayerActionState.isIncapacitated(p)||p.level().getGameTime()>=s.expires){end(p,false);return false;}
        return true;
    }
    public static void action(ServerPlayer p,int action){
        if(action==3){if(ACTIVE.containsKey(p))end(p,false);return;}
        if(action==0){
            if(ACTIVE.containsKey(p)||!p.isAlive()||p.isCreative()||p.isSpectator()||p.isPassenger()
                    ||PlayerActionState.isIncapacitated(p)||!ColdEventHandler.isColdActiveFor(p)
                    ||com.snowyrails.world.StartupPreparation.pending(p))return;
            var cold=p.getCapability(PlayerColdProvider.PLAYER_COLD).orElse(null);
            var d=p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);long now=p.level().getGameTime();
            if(cold==null||!cold.isInitialized()||cold.isCozy()||cold.getColdTimerTicks()>cold.getMaxColdTicks()*3/4
                    ||now<d.getLong("SnowyNextExercise"))return;
            d.putLong("SnowyNextExercise",now+1200);p.getPersistentData().put(Player.PERSISTED_NBT_TAG,d);
            ACTIVE.put(p,new Session(now));sync(p);return;
        }
        if(!pending(p))return;var s=ACTIVE.get(p);
        if(s.tap(action,p.level().getGameTime())){if(s.score>=12)end(p,true);else sync(p);}
    }
    private static void sync(ServerPlayer p){var s=ACTIVE.get(p);if(s!=null)ModNetwork.sendToPlayer(p,new TrainingPackets.ExerciseS2C(true,s.score,(int)Math.max(0,s.expires-p.level().getGameTime()),false));}
    private static void end(ServerPlayer p,boolean success){
        if(ACTIVE.remove(p)==null)return;
        if(success)p.getCapability(PlayerColdProvider.PLAYER_COLD).ifPresent(c->{c.addWarmth(Math.max(200,c.getMaxColdTicks()/3));c.setNeedsWarmthRecheck(true);ColdEventHandler.syncPlayerToAll(p,c);});
        ModNetwork.sendToPlayer(p,new TrainingPackets.ExerciseS2C(false,0,0,success));
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e){if(e.phase==TickEvent.Phase.END&&e.player instanceof ServerPlayer p&&ACTIVE.containsKey(p))pending(p);}
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){ACTIVE.remove(e.getEntity());}
    @SubscribeEvent public static void travel(PlayerEvent.PlayerChangedDimensionEvent e){if(e.getEntity() instanceof ServerPlayer p)end(p,false);}
}
