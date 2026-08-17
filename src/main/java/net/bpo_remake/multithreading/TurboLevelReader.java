package net.bpo_remake.multithreading;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
//import net.minecraft.block.material.Material; //REMOVED
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.Registry;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.bpo_remake.api.IServerChunkProvider;

public class TurboLevelReader {

	public final BlockState nullreturnstate = Blocks.AIR.defaultBlockState();
	public final FluidState nullreturnFstate = Fluids.EMPTY.defaultFluidState();
	public final Level world;
	private ChunkAccess chunkCash = null;
	private long chunkPosCash = 0;
	private boolean newChunkCash = true;
	
	public final boolean isClient;

	public TurboLevelReader(Level world) {
		this.isClient = world.isClientSide;
		this.world = world;
	}

	public ChunkAccess getIChunk(int blockX, int blockZ) {
		long lpos = ChunkPos.asLong(blockX >> 4, blockZ >> 4);
		if (newChunkCash || lpos != chunkPosCash) {
			newChunkCash = false;
			ChunkSource prov = world.getChunkSource();
			if (isClient) {
				chunkCash = prov.getChunkNow(blockX >> 4, blockZ >> 4);
			} else {
				chunkCash = ((IServerChunkProvider) prov).getCustomChunk(lpos);
			}
			chunkPosCash = lpos;
		}
		return chunkCash;
	}

	public ChunkAccess getIChunk(BlockPos pos) {
		return getIChunk(pos.getX(), pos.getZ());
	}

	public LevelChunk getChunk(BlockPos pos) {
		ChunkAccess iChunk = getIChunk(pos);
		if (iChunk != null && iChunk instanceof LevelChunk) {
			return (LevelChunk) iChunk;
		}
		return null;
	}

	public BlockState getBlockState(BlockPos pos) {
		ChunkAccess chunk = getIChunk(pos);
		if (chunk == null) {
			return nullreturnstate;
		}
		BlockState ssss = chunk.getBlockState(pos);
		if (ssss == null) {
			return nullreturnstate;
		}

		return ssss;
	}

	public FluidState getFluidState(BlockPos pos) {
		ChunkAccess chunk = getIChunk(pos);
		if (chunk == null) {
			return nullreturnFstate;
		}
		FluidState ssss = chunk.getFluidState(pos);
		if (ssss == null) {
			return nullreturnFstate;
		}

		return ssss;
	}

	public LevelChunkSection getChunkSection(BlockPos pos, boolean create) {
		LevelChunk chunk = getChunk(pos);
		if (chunk == null) {
			return null;
		}
		int y = pos.getY();
		if (chunk.isOutsideBuildHeight(y)) {
			return null;
		}
		int sectionIndex = chunk.getSectionIndex(y);
		LevelChunkSection[] chunksections = chunk.getSections();
		LevelChunkSection sec = chunksections[sectionIndex];
		if (sec == null && create) {
			Registry<Biome> biomeRegistry = chunk.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
			
			// 4. Instantiate with the registry reference
			sec = new LevelChunkSection(biomeRegistry);
			chunksections[sectionIndex] = sec;
		}
		return sec;
	}

	public BlockEntity getBlockEntity(BlockPos pos) {
		LevelChunk ch = getChunk(pos);
		if (ch != null) {
			LevelChunk.EntityCreationType creationType = (world != null && world.getServer() != null && !world.getServer().isSameThread())
					? LevelChunk.EntityCreationType.CHECK 
					: LevelChunk.EntityCreationType.IMMEDIATE;

			return ch.getBlockEntity(pos, creationType);
		}
		return null;
	}

	// STATIC

	public static Set<BlockPos> getBlockPoses(AABB aabb) {
		int x0 = (int) Math.floor(aabb.minX);
		int y0 = (int) Math.floor(aabb.minY);
		int z0 = (int) Math.floor(aabb.minZ);

		int x2 = (int) Math.ceil(aabb.maxX);
		int y2 = (int) Math.ceil(aabb.maxY);
		int z2 = (int) Math.ceil(aabb.maxZ);

		Set<BlockPos> set = new HashSet<>();
		for (int x = x0; x <= x2; x++) {
			for (int y = y0; y <= y2; y++) {
				for (int z = z0; z <= z2; z++) {
					set.add(new BlockPos(x, y, z));
				}
			}
		}
		return set;
	}

	public static boolean isAir(BlockState state) {
		return state.isAir();
	}
}