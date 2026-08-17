package net.bpo_remake.util.interfaces;

import net.minecraft.world.level.chunk.LevelChunkSection;
import net.bpo_remake.util.data.ChunkSectionAdditionalData;

public interface IChunkSectionExtended {	
	public ChunkSectionAdditionalData getData();
	public void setData(ChunkSectionAdditionalData data);

	public static ChunkSectionAdditionalData getData(LevelChunkSection section) {
		return ((IChunkSectionExtended) section).getData();
	}

	public static void setData(ChunkSectionAdditionalData data, LevelChunkSection section) {
		((IChunkSectionExtended) section).setData(data);
	}
}