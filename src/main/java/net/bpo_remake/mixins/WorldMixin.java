package net.bpo_remake.mixins;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.bpo_remake.blockphysics.BFManager;

@Mixin(Level.class)
public abstract class WorldMixin {

    @Inject(
        method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", 
        at = @At(
            value = "INVOKE", 
            target = "Lnet/minecraft/world/level/chunk/LevelChunk;setBlockState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Z)Lnet/minecraft/world/level/block/state/BlockState;", 
            shift = At.Shift.BEFORE
        )
    )
    private void onSetBlockState(BlockPos pos, BlockState newState, int flags, int recursionLeft, CallbackInfoReturnable<Boolean> cir) {
        Level world = (Level) (Object) this;
        
        if (!world.isClientSide && world instanceof ServerLevel serverLevel) {
            // Retrieve oldState before setBlockState modifies the chunk
            BlockState oldState = world.getBlockState(pos);
            LevelChunk chunk = world.getChunkAt(pos);

            if (chunk != null && !chunk.isEmpty()) {
                BFManager.addOnAddedTask(serverLevel, pos, newState, oldState, flags, chunk);
            }
        }
    }
}