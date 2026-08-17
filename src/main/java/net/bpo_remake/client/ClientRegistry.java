package net.bpo_remake.client;

import net.minecraft.world.entity.EntityType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.EntityRenderersEvent; // NEW
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.bpo_remake.BPO_Remake;
import net.bpo_remake.client.models.AdvancedFallingBlockRenderer;
import net.bpo_remake.client.particles.ExplodeParticle;
import net.bpo_remake.entity.AdvancedFallingBlockEntity;
import net.bpo_remake.registry.Entities;
import net.bpo_remake.registry.ParticleTypesReg;

@OnlyIn(Dist.CLIENT)
@Mod.EventBusSubscriber(value = Dist.CLIENT, modid = BPO_Remake.MOD_ID, bus = Bus.MOD)
public class ClientRegistry {

    @SubscribeEvent
    @SuppressWarnings("unchecked")
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(
            (EntityType<AdvancedFallingBlockEntity>) Entities.ADVANCED_FALLING_BLOCK.get(), 
            AdvancedFallingBlockRenderer::new
        );
    }

    @SubscribeEvent
    public static void refParticleFactory(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(ParticleTypesReg.EXPLODE.get(), ExplodeParticle.ExplodeParticleFactory::new);
    }   
}