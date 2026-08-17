package net.bpo_remake.mixins.multithreading;

import java.util.concurrent.locks.ReentrantLock;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.world.level.chunk.PalettedContainer;

@Mixin(value = { PalettedContainer.class })
public abstract class PalettedContainerMixin<T> {

    @Unique
    private final ReentrantLock bpo$lock = new ReentrantLock();

    /**
     * Disable Mojang's ThreadingDetector assertions. acquire() and release() 
     * are called asynchronously across different threads in 1.20.1 worldgen futures.
     */
    @Inject(method = "acquire", at = @At("HEAD"), cancellable = true)
    private void onAcquire(CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(method = "release", at = @At("HEAD"), cancellable = true)
    private void onRelease(CallbackInfo ci) {
        ci.cancel();
    }

    /* --- Thread-safe reads and writes for BPO physics threads --- */

    @Inject(method = "get(I)Ljava/lang/Object;", at = @At("HEAD"))
    private void onGetHead(int index, CallbackInfoReturnable<T> ci) {
        this.bpo$lock.lock();
    }

    @Inject(method = "get(I)Ljava/lang/Object;", at = @At("RETURN"))
    private void onGetReturn(int index, CallbackInfoReturnable<T> ci) {
        this.bpo$lock.unlock();
    }

    @Inject(method = "getAndSet(ILjava/lang/Object;)Ljava/lang/Object;", at = @At("HEAD"))
    private void onGetAndSetHead(int index, T state, CallbackInfoReturnable<T> ci) {
        this.bpo$lock.lock();
    }

    @Inject(method = "getAndSet(ILjava/lang/Object;)Ljava/lang/Object;", at = @At("RETURN"))
    private void onGetAndSetReturn(int index, T state, CallbackInfoReturnable<T> ci) {
        this.bpo$lock.unlock();
    }

    @Inject(method = "set(ILjava/lang/Object;)V", at = @At("HEAD"))
    private void onSetHead(int index, T state, CallbackInfo ci) {
        this.bpo$lock.lock();
    }

    @Inject(method = "set(ILjava/lang/Object;)V", at = @At("RETURN"))
    private void onSetReturn(int index, T state, CallbackInfo ci) {
        this.bpo$lock.unlock();
    }
}