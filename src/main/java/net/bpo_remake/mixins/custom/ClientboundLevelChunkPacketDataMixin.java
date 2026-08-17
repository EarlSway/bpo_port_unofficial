package net.bpo_remake.mixins.custom;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.world.level.chunk.LevelChunk;
import net.bpo_remake.util.data.capability.ChunkCapabilityData;

@Mixin(ClientboundLevelChunkPacketData.class)
public class ClientboundLevelChunkPacketDataMixin {

    /**
     * Appends custom capability bytes to the chunk payload buffer when constructed on the server.
     */
    @Inject(method = "extractChunkData", at = @At("RETURN"))
    private static void onExtractChunkData(FriendlyByteBuf buf, LevelChunk chunk, CallbackInfo ci) {
        ChunkCapabilityData.apply(chunk, dat -> dat.write(buf));
    }

    /**
     * Increases the allocated buffer size by the extra capability byte count.
     */
    @Inject(method = "calculateChunkSize", at = @At("RETURN"), cancellable = true)
    private static void onCalculateChunkSize(LevelChunk chunk, CallbackInfoReturnable<Integer> ci) {
        int originalSize = ci.getReturnValue();
        int[] extraSize = new int[]{0};
        
        ChunkCapabilityData.apply(chunk, dat -> extraSize[0] += dat.getSize());
        
        ci.setReturnValue(originalSize + extraSize[0]);
    }
}