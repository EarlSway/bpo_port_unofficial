package net.bpo_remake.mixins.block;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.util.RandomSource;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;

@Mixin(value = { FallingBlock.class })
public abstract class FallingBlockMixin {

	@Inject(method = "onPlace", at = @At(value = "HEAD"), cancellable = true)
	public void onPlace(BlockState state, Level worldIn, BlockPos pos, BlockState oldState, boolean isMoving, CallbackInfo ci) {
		ci.cancel();
	}

	@Inject(method = "tick", at = @At(value = "HEAD"), cancellable = true)
	public void tickM(BlockState state, ServerLevel w, BlockPos pos, RandomSource randomIn, CallbackInfo ci) {
		ci.cancel();
	}
	
}