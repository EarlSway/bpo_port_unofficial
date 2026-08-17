package net.bpo_remake.mixins;

import java.util.function.BooleanSupplier;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.world.entity.Entity;
import net.minecraft.server.level.ServerLevel;
import net.bpo_remake.blockphysics.WWS;

@Mixin(value = { ServerLevel.class })
public abstract class ServerLevelMixin {

    // Fixed: Injecting at the END of ServerLevel's tick method instead of counting profiler calls
    @Inject(method = "tick", at = @At("TAIL"))
    public void afterEntityTick(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        WWS.afterEntityTick();
    }

    @Inject(method = "tickNonPassenger", at = @At(value = "HEAD"))
    public void onTickNonPassenger(Entity entity, CallbackInfo ci) {
        WWS.tickEntity(entity);
    }
}