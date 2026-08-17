package net.bpo_remake.mixins.block;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.bpo_remake.blockphysics.BFManager;

@Mixin(value = { Block.class })
public abstract class BlockMixin {

    @Inject(method = "stepOn", at = @At(value = "HEAD"))
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity, CallbackInfo ci) {
        BFManager.stepOnBlock(level, pos, entity, state);
    }
}