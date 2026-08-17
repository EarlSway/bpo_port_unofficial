package net.bpo_remake.mixins.custom;

import java.util.function.Consumer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.bpo_remake.util.data.capability.ChunkCapabilityData;

@Mixin(LevelChunk.class)
public class ChunkMixin {

    @OnlyIn(Dist.CLIENT)
    @Inject(method = "replaceWithPacketData", at = @At("TAIL"))
    private void onReplaceWithPacketData(
        FriendlyByteBuf packetBufferIn, 
        CompoundTag nbtIn, 
        Consumer<ClientboundLevelChunkPacketData.BlockEntityTagOutput> consumer, 
        CallbackInfo ci
    ) {
        ChunkCapabilityData.apply((LevelChunk) (Object) this, dat -> dat.read(packetBufferIn));
    }
}