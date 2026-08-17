package net.bpo_remake.registry;

import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.particles.ParticleType;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.bpo_remake.BPO_Remake;

public class ParticleTypesReg {
	
    public static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, BPO_Remake.MOD_ID);

	public static final RegistryObject<SimpleParticleType> EXPLODE = PARTICLES.register("explode", () -> new SimpleParticleType(false));

	
	public static void register() {
		PARTICLES.register(FMLJavaModLoadingContext.get().getModEventBus());
	}

}
