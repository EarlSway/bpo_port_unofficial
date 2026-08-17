package net.bpo_remake.mixins.custom;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;

@Mixin(ChunkMap.class)
public interface ChunkManagerMixin {

	@Invoker("getChunks") 
    Iterable<ChunkHolder> getLoadedChunks();
}
