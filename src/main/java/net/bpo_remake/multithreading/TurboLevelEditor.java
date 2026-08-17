package net.bpo_remake.multithreading;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.core.Registry;


public class TurboLevelEditor {

	public final BlockState nullreturnstate = Blocks.AIR.defaultBlockState();
	public final TurboLevelReader reader;
	public final Action<BlockPos, BlockState, BlockState, Level> action;

	public TurboLevelEditor(TurboLevelReader reader, Action<BlockPos, BlockState, BlockState, Level> act) {
		this.reader = reader;
		this.action = act;
	}	
	
	public BlockState setState(BlockPos pos, BlockState newState) {

		BlockState oldState = setMaskedBlockState(pos, newState);
		if (oldState != null) {
			action.applyAction(pos, newState, oldState, reader.world);

		} else {
			return nullreturnstate;
		}
		return oldState;
	}

	
	public BlockState setMaskedBlockState(BlockPos pos, BlockState state) {
		LevelChunk chunk = reader.getChunk(pos);
		if (chunk == null) {
			return null;
		}

		int y = pos.getY();
		// 1. Use the level's actual height limits (-64 to 319 in 1.20.1)
		if (chunk.isOutsideBuildHeight(y)) {
			return null;
		}

		// 2. Safely compute section index accounting for negative Y coordinates
		int sectionIndex = chunk.getSectionIndex(y);
		LevelChunkSection[] chunksections = chunk.getSections();
		LevelChunkSection sec = chunksections[sectionIndex];

		if (sec == null) {
			// 3. Fetch the biome registry from the chunk's level
			Registry<Biome> biomeRegistry = chunk.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
			
			// 4. Instantiate with the registry reference
			sec = new LevelChunkSection(biomeRegistry);
			chunksections[sectionIndex] = sec;
		}

		// 5. Place block using coordinate masks within the 16x16x16 section
		BlockState setted = sec.setBlockState(pos.getX() & 15, y & 15, pos.getZ() & 15, state);

		return setted;
	}

	public static interface Action<P extends BlockPos, A extends BlockState, B extends BlockState, W extends Level> {
		public void applyAction(P pos, A newState, B oldState, W w);
	}
}