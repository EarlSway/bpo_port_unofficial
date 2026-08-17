package net.bpo_remake.blockphysics.explosion;

import java.util.concurrent.ConcurrentSkipListMap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.BlockTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.bpo_remake.blockphysics.WWS;
import net.bpo_remake.util.IndexedCord;
import net.bpo_remake.multithreading.TurboLevelReader;
import net.bpo_remake.util.blockupdate.WWSGlobal;

public class CustomExplosion extends IndexedCord {


	public final TurboLevelReader reader;

	public float maxPressure;

	public final float power;
	public final Vec3 pos;
	public final ServerLevel world;
	public final Explosion explosion;

	public final int x0, y0, z0;

	public final ConcurrentSkipListMap<Long, EFChunk> map;

	public CustomExplosion(Level world, Vec3 pos, float power, Explosion explosion) {
		this.reader = new TurboLevelReader(world);
		this.world = (ServerLevel) world;
		this.pos = pos;
		this.power = power;
		this.explosion = explosion;
		this.x0 = ((int) pos.x >> 4) << 4;
		this.y0 = ((int) pos.y >> 4) << 4;
		this.z0 = ((int) pos.z >> 4) << 4;
		
		WWS wws = WWSGlobal.get(world).getTyped(WWS.class);
		this.map = wws.explosionMap;
		//wws.explosions.add(this);
	}

	public EFChunk getOrCreate(long index) {
		return map.computeIfAbsent(index, (i) -> new EFChunk(i, this));
		//return map.computeIfAbsentPartial(index, (i) -> new EFChunk(i, this));
	}

	public void explode() {
		int sectionX = SectionPos.blockToSectionCoord(pos.x);
		int sectionY = SectionPos.blockToSectionCoord(pos.y);
		int sectionZ = SectionPos.blockToSectionCoord(pos.z);

		long index = SectionPos.asLong(sectionX, sectionY, sectionZ);
		EFChunk c = getOrCreate(index);

		// Floor positions properly for local section offsets (0..15)
		int localX = ((int) Math.floor(pos.x)) & 15;
		int localY = ((int) Math.floor(pos.y)) & 15;
		int localZ = ((int) Math.floor(pos.z)) & 15;

		c.setInit(localX, localY, localZ, power * 10);
	}

	void debug(int x, int y, int z, float p, float v) {

		v = (float) Math.sqrt(v);

		Block[] blocks2 = new Block[] { Blocks.AIR,  Blocks.AIR,  Blocks.AIR, Blocks.BROWN_STAINED_GLASS, Blocks.RED_STAINED_GLASS,
				Blocks.ORANGE_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS, Blocks.LIME_STAINED_GLASS,
				Blocks.GREEN_STAINED_GLASS, Blocks.CYAN_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS,
				Blocks.BLUE_STAINED_GLASS, Blocks.PURPLE_STAINED_GLASS, Blocks.WHITE_STAINED_GLASS };

		int i = (int) (p * 12);
		int i2 = (int) (v * 5);

		if (i < 0) {
			i = 0;
		}
		if (i2 < 0) {
			i2 = 0;
		}
		if (i >= blocks2.length) {
			i = blocks2.length - 1;
		}
		if (i2 >= blocks2.length) {
			i2 = blocks2.length - 1;
		}

		BlockState bs = world.getBlockState(new BlockPos(x, y, z));

		if (bs.is(BlockTags.IMPERMEABLE) || bs.is(Blocks.AIR)) {
			world.setBlock(new BlockPos(x, y, z), blocks2[i].defaultBlockState(), 18);
		}
	}

}
