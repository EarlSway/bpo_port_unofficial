package net.bpo_remake.util.collision;

import java.util.HashSet;
import java.util.Set;

import it.unimi.dsi.fastutil.longs.Long2ObjectArrayMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.bpo_remake.blockphysics.WWS;
import net.bpo_remake.util.collision.CollisionChunk.CollisionChunkSection;
import net.bpo_remake.util.other.Pair;

public class CollisionMap {

	public Long2ObjectArrayMap<CollisionChunk> chunks = new Long2ObjectArrayMap<>();
	public final WWS owner;

	public CollisionMap(WWS wws) {
		this.owner = wws;
	}

	public void clear() {
		// chunks = new Long2ObjectArrayMap<>();
		Long2ObjectArrayMap<CollisionChunk> chunks2 = new Long2ObjectArrayMap<>();
		chunks.forEach((p, c) -> {
			if (!c.clearAndCheck4Empty()) {
				chunks2.put((long) p, c);
			}
		});
		chunks = chunks2;
	}

	public void tick() {
		clear();
		chunks.forEach((p, c) -> c.tick());
	}

	public Set<AABB> getBoxesExeptE(Entity e, AABB area) {
		int x0 = ((int) Math.floor(area.minX - 2)) >> 4;
		int z0 = ((int) Math.floor(area.minZ - 2)) >> 4;

		int xe = ((int) Math.floor(area.maxX + 2)) >> 4;
		int ze = ((int) Math.floor(area.maxZ + 2)) >> 4;

		// Stream<Map.Entry<Entity, AABB>> stream = Stream.empty();
		Set<AABB> set = new HashSet<>();

		for (int x = x0; x <= xe; x++) {
			for (int z = z0; z <= ze; z++) {
				ChunkPos cpos = new ChunkPos(x, z);
				CollisionChunk chunk = getChunk(cpos);
				set.addAll(chunk.getBoxesExeptE(e, area));
			}
		}

		return set;
	}

	public Set<Pair<Entity, AABB>> getEntities(AABB area) {
		int x0 = ((int) Math.floor(area.minX - 2)) >> 4;
		int z0 = ((int) Math.floor(area.minZ - 2)) >> 4;

		int xe = ((int) Math.floor(area.maxX + 2)) >> 4;
		int ze = ((int) Math.floor(area.maxZ + 2)) >> 4;

		Set<Pair<Entity, AABB>> set = new HashSet<>();

		for (int x = x0; x <= xe; x++) {
			for (int z = z0; z <= ze; z++) {
				ChunkPos cpos = new ChunkPos(x, z);
				CollisionChunk chunk = getChunk(cpos);
				set.addAll(chunk.getEntities(area));
			}
		}

		return set;
	}

	public void addEntity(Entity e) {
		// FIX 1: Prevent adding null entities
		if (e == null) {
			return;
		}

		AABB box = e.getBoundingBox();
		if (box == null) {
			return;
		}

		BlockPos pos = e.blockPosition();
		
		// FIX 2: Account for 1.20.1 negative build height (-64 to 320)
		int sectionY = SectionPos.blockToSectionCoord(pos.getY()); 
		int minSectionY = SectionPos.blockToSectionCoord(e.level().getMinBuildHeight()); // -4
		int maxSectionY = SectionPos.blockToSectionCoord(e.level().getMaxBuildHeight() - 1); // 19

		if (sectionY < minSectionY || sectionY > maxSectionY) {
			return;
		}

		CollisionChunk chunk = getChunk(pos);
		if (chunk != null) {
			// Map relative section index (0 to 23) if storing in an array
			CollisionChunkSection section = chunk.getSection(sectionY);
			if (section != null) {
				section.addEntity(e, box);
			}
		}
	}

	public void addBox(Entity e, AABB box) {
		BlockPos pos = e.blockPosition();
		int y = pos.getY() >> 4;
		if (y > 15 || y < 0) {
			return;
		}
		CollisionChunk chunk = getChunk(pos);
		chunk.getSection(y).addBox(e, box);
	}

	public boolean addBox(BlockPos pos, int time) {
		int y = pos.getY() >> 4;
		if (y > 15 || y < 0) {
			return false;
		}
		CollisionChunk chunk = getChunk(pos);
		return chunk.getSection(y).addBox(pos, time);
	}

	public boolean removeBox(BlockPos pos) {
		int y = pos.getY() >> 4;
		if (y > 15 || y < 0) {
			return false;
		}
		CollisionChunk chunk = getChunk(pos);
		return chunk.getSection(y).removeBox(pos);
	}

	public void removeBox(Entity e) {
		BlockPos pos = e.blockPosition();
		int y = pos.getY() >> 4;
		if (y > 15 || y < 0) {
			return;
		}
		CollisionChunk chunk = getChunk(pos);
		chunk.getSection(y).removeBox(e);
	}

	public CollisionChunk getChunk(BlockPos pos) {
		ChunkPos cp = new ChunkPos(pos);
		return getChunk(cp);
	}

	public CollisionChunk getChunk(ChunkPos cp) {
		long lp = cp.toLong();
		synchronized (chunks) {
			CollisionChunk chunk = chunks.get(lp);
			if (chunk == null) {
				chunk = new CollisionChunk(this);
				chunks.put(lp, chunk);
			}
			return chunk;
		}
	}
}