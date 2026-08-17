package net.bpo_remake.mixins;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import net.minecraft.world.level.Explosion;
import net.bpo_remake.BPO_Remake_Config;
import net.bpo_remake.util.Interface.IExplosionMix;

@Mixin(value = { Explosion.class })
public class ExplosionMixin implements IExplosionMix {

    @Shadow
    private float radius;

    @Override
    public float getPower() {
        return radius;
    }

    @ModifyVariable(
        method = "<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Explosion$BlockInteraction;)V", 
        at = @At("HEAD"), 
        ordinal = 0, 
        argsOnly = true
    )
    private static float modifyRadiusArgument(float radius) {
        return (float) (radius * BPO_Remake_Config.MAIN.explosionMultiplier);
    }
}