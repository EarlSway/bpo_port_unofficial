package net.bpo_remake.registry;

import net.minecraft.world.entity.EntityType;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.bpo_remake.BPO_Remake;
import net.bpo_remake.entity.AdvancedFallingBlockEntity;

public class Entities {

	static final String AFBID = "advanced_falling_block";
	
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, BPO_Remake.MOD_ID);
    
	public static final RegistryObject<EntityType<?>> ADVANCED_FALLING_BLOCK = ENTITIES.register(AFBID, () -> AdvancedFallingBlockEntity.getForReg(AFBID));
	
	public static void register() {
		ENTITIES.register(FMLJavaModLoadingContext.get().getModEventBus());
	}
}