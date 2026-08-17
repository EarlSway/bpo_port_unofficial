package net.bpo_remake.api;

import net.minecraft.world.level.chunk.ChunkAccess;

public interface IServerChunkProvider {
    public ChunkAccess getCustomChunk(long l);
}