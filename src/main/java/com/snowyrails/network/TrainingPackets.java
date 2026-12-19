package com.snowyrails.network;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import java.util.function.Supplier;
public final class TrainingPackets {
    private TrainingPackets(){}
    public record TutorialC2S(boolean enabled){
        public static void encode(TutorialC2S p,FriendlyByteBuf b){b.writeBoolean(p.enabled);}
        public static TutorialC2S decode(FriendlyByteBuf b){return new TutorialC2S(b.readBoolean());}
        public static void handle(TutorialC2S p,Supplier<NetworkEvent.Context> c){var player=c.get().getSender();if(player!=null)com.snowyrails.world.TutorialProgress.choose(player,p.enabled);}
    }
    public record TutorialS2C(int state){
        public static void encode(TutorialS2C p,FriendlyByteBuf b){b.writeInt(p.state);}
        public static TutorialS2C decode(FriendlyByteBuf b){return new TutorialS2C(b.readInt());}
        public static void handle(TutorialS2C p,Supplier<NetworkEvent.Context> c){DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.snowyrails.client.ClientTutorial.apply(p.state));}
    }
    public record HintS2C(String key){
        public static void encode(HintS2C p,FriendlyByteBuf b){b.writeUtf(p.key,96);}
        public static HintS2C decode(FriendlyByteBuf b){return new HintS2C(b.readUtf(96));}
        public static void handle(HintS2C p,Supplier<NetworkEvent.Context> c){DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.snowyrails.client.JourneyBriefing.show(p.key));}
    }
    public record ExerciseC2S(byte action){
        public static void encode(ExerciseC2S p,FriendlyByteBuf b){b.writeByte(p.action);}
        public static ExerciseC2S decode(FriendlyByteBuf b){return new ExerciseC2S(b.readByte());}
        public static void handle(ExerciseC2S p,Supplier<NetworkEvent.Context> c){var player=c.get().getSender();if(player!=null)com.snowyrails.cold.WarmingExercise.action(player,p.action);}
    }
    public record ExerciseS2C(boolean active,int score,int ticks,boolean success){
        public static void encode(ExerciseS2C p,FriendlyByteBuf b){b.writeBoolean(p.active);b.writeVarInt(p.score);b.writeVarInt(p.ticks);b.writeBoolean(p.success);}
        public static ExerciseS2C decode(FriendlyByteBuf b){return new ExerciseS2C(b.readBoolean(),b.readVarInt(),b.readVarInt(),b.readBoolean());}
        public static void handle(ExerciseS2C p,Supplier<NetworkEvent.Context> c){DistExecutor.unsafeRunWhenOn(Dist.CLIENT,()->()->com.snowyrails.client.ClientExercise.receive(p));}
    }
}
