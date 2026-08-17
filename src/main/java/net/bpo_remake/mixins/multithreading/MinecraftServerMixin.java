package net.bpo_remake.mixins.multithreading;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.server.MinecraftServer;
import net.bpo_remake.multithreading.MTHooks;

@Mixin(value = { MinecraftServer.class })
public class MinecraftServerMixin {

    @Shadow
    private ProfilerFiller profiler;

    // Fixed: Method is now 'tickChildren' and uses 'popPush' instead of 'endStartSection'
    @Inject(
        method = "tickChildren", 
        at = @At(
            value = "INVOKE", 
            target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", 
            ordinal = 1
        )
    )
    private void tickHook(CallbackInfo ci) {
        MTHooks.afterLevelsTick(profiler, (MinecraftServer) (Object) this);
    }
}