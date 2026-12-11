package com.snowyrails.registry;
import com.snowyrails.SnowyRailsMod;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.*;
public final class ModWeaponParticles {
    public static final DeferredRegister<net.minecraft.core.particles.ParticleType<?>> TYPES=DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES,SnowyRailsMod.MOD_ID);
    public static final RegistryObject<SimpleParticleType> FLASH=TYPES.register("weapon_flash",()->new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> POWDER=TYPES.register("weapon_powder",()->new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> DUST=TYPES.register("weapon_dust",()->new SimpleParticleType(false));
}
