package net.bpo_remake.registry;

import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.bpo_remake.BPO_Remake;

public class DataSerialize {

    // 1. Use create(ResourceKey, String) instead of passing the supplier object directly
    public static final DeferredRegister<EntityDataSerializer<?>> SERIALIZERS = 
            DeferredRegister.create(ForgeRegistries.Keys.ENTITY_DATA_SERIALIZERS, BPO_Remake.MOD_ID);

    // 2. Implement EntityDataSerializer directly using EntityDataSerializer.simple
    public static final EntityDataSerializer<Vec3> VS = EntityDataSerializer.simple(
            (buf, vec) -> {
                buf.writeDouble(vec.x);
                buf.writeDouble(vec.y);
                buf.writeDouble(vec.z);
            },
            buf -> new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble())
    );

    // 3. Register the serializer directly without DataSerializerEntry
    public static final RegistryObject<EntityDataSerializer<?>> VEC_SERIALIZER = 
            SERIALIZERS.register("vec3d_serializer", () -> VS);

    public static void register() {     
        SERIALIZERS.register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}