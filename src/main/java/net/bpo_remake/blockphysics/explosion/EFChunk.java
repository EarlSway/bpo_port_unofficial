package net.bpo_remake.blockphysics.explosion;

import java.util.Arrays;
import java.util.BitSet;
import java.util.function.IntConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import net.bpo_remake.blockphysics.BlockPhysicsData;
import net.bpo_remake.blockphysics.WWS;
import net.bpo_remake.entity.AdvancedFallingBlockEntity;
import net.bpo_remake.network.ExplosionPacket;
import net.bpo_remake.util.BFUtils;
import net.bpo_remake.util.IndexedCord4B;
import net.bpo_remake.util.blockupdate.BlockUpdataer;
import net.bpo_remake.network.PacketHandler;

public class EFChunk extends IndexedCord4B {

	public ExplosionPacket packet;
	int datIndex;

	public final int x, y, z;

	public final CustomExplosion exp;

	public float[] vx = new float[4096];
	public float[] vy = new float[4096];
	public float[] vz = new float[4096];
	public float[] p = new float[4096];
	public float[] dp = new float[4096];

	public int emptyLife = 0;
	public float mp = 1488;

	BitSet tickIndexes = new BitSet(4096);
	BitSet nextTickIndexes = new BitSet(4096);

	public EFChunk(long index, CustomExplosion exp) {
		this.x = SectionPos.x(index);
		this.y = SectionPos.y(index);
		this.z = SectionPos.z(index);
		this.exp = exp;

		this.packet = new ExplosionPacket(WWS.EX_STEPS, x, y, z);
	}

	public void reset() {
		if (!packet.isEmpty) {
			ServerChunkCache scp = (ServerChunkCache) exp.world.getChunkSource();
			scp.chunkMap.getPlayers(new ChunkPos(x, z), false).forEach(p -> PacketHandler.send(p, packet));
		}
		packet = new ExplosionPacket(WWS.EX_STEPS, x, y, z);
	}

	public void setInit(int dx, int dy, int dz, float pressure) {
		int index = index(dx, dy, dz);
		tickIndexes.set(index);
		p[index] = pressure;

		float dp = pressure * -0.36f;
		vx[index] = dp;
		vy[index] = dp;
		vz[index] = dp;
	}

	public boolean isEmpty() {
		return emptyLife > 3;
	}

	public static boolean isEmpty(float p, float v) {
		return (p < 0.5 && v < 0.5) || p < .001;
	}

	public void iterate(IntConsumer func) {
		int index = -1;
		while ((index = tickIndexes.nextSetBit(index + 1)) != -1) {
			func.accept(index);
		}
	}

	public void swap() {
		tickIndexes = nextTickIndexes;
		nextTickIndexes = new BitSet(4096);

		packet.cords = new BitSet(4096);
		packet.data = new byte[tickIndexes.length() * 3];
		datIndex = 0;
		iterate((index) -> {
			reactIter(index);
			pack(index, packet.cords);
		});
		dp = new float[4096];
		packet.data = Arrays.copyOf(packet.data, datIndex);
		if (datIndex > 0) {
			packet.isEmpty = false;
		}
		packet.writeStep();
	}

	public void pack(int i, BitSet set) {
		float l = lens(vx[i], vy[i], vz[i]);

		if (p[i] > .2 && p[i] + l > 2) {
			packet.data[datIndex] = (byte) ((byte) (vx[i] * 127 / l) & 255);
			packet.data[datIndex + 1] = (byte) ((byte) (vy[i] * 127 / l) & 255);
			packet.data[datIndex + 2] = (byte) ((byte) (vz[i] * 127 / l) & 255);

			set.set(i);
			datIndex += 3;
		}
	}

	public void addTick(int index) {
		nextTickIndexes.set(index);
	}

	public void tickA() {
		iterate((index) -> {
			p2vel(x(index), y(index), z(index));
		});
	}

	public void tickB() {
		mp = 0;
		iterate((index) -> {
			vel2p(x(index), y(index), z(index));
		});
		if (mp > 1.8f) {
			emptyLife = 0;
		}
	}

	private EFChunk getOrCreate(int x, int y, int z) {
		final int i16 = ~15;
		if ((x & i16) == 0 && (y & i16) == 0 && (z & i16) == 0) {
			return this;
		} else {
			return exp.getOrCreate(byBlockPos((this.x << 4) + x, (this.y << 4) + y, (this.z << 4) + z));
		}
	}

	public void vel2p(int x, int y, int z) {
		int i = index(x, y, z);

		int ix = index(x - 1, y, z);
		int iy = index(x, y - 1, z);
		int iz = index(x, y, z - 1);

		EFChunk cx = getOrCreate(x - 1, y, z);
		EFChunk cy = getOrCreate(x, y - 1, z);
		EFChunk cz = getOrCreate(x, y, z - 1);

		float dp = 0.0f;
		float dx = cx.vx[ix] - vx[i];
		float dy = cy.vy[iy] - vy[i];
		float dz = cz.vz[iz] - vz[i];

		dp += (dx *= 0.33F);
		dp += (dy *= 0.33F);
		dp += (dz *= 0.33F);

		p[i] *= 0.999F;
		p[i] += dp;

		this.dp[i] += p[i];

		if (p[i] < 0) {
			p[i] = 0;
		}

		float sp = Math.abs(p[i]);
		float sv = lens(vx[i], vy[i], vz[i]);
		mp = Math.max(sp, mp);

		exp.maxPressure = Math.max(exp.maxPressure, p[i]);

		if (!isEmpty(sp, sv)) {
			addTick(i);
			cx.addTick(ix);
			cy.addTick(iy);
			cz.addTick(iz);
			getOrCreate(x + 1, y, z).addTick(index(x + 1, y, z));
			getOrCreate(x, y + 1, z).addTick(index(x, y + 1, z));
			getOrCreate(x, y, z + 1).addTick(index(x, y, z + 1));
		} else {
			p[i] *= 0.91f;
			vx[i] *= .91f;
			vy[i] *= .91f;
			vz[i] *= .91f;
		}
	}

	public void p2vel(int x, int y, int z) {
		int i = index(x, y, z);

		int ix = index(x + 1, y, z);
		int iy = index(x, y + 1, z);
		int iz = index(x, y, z + 1);

		EFChunk cx = getOrCreate(x + 1, y, z);
		EFChunk cy = getOrCreate(x, y + 1, z);
		EFChunk cz = getOrCreate(x, y, z + 1);

		float dx = p[i] - cx.p[ix];
		float dy = p[i] - cy.p[iy];
		float dz = p[i] - cz.p[iz];

		final float k = 0.33f;

		vx[i] *= 0.999F;
		vy[i] *= 0.999F;
		vz[i] *= 0.999F;

		dx *= k;
		dy *= k;
		dz *= k;

		vx[i] += dx;
		vy[i] += dy;
		vz[i] += dz;

		dp[i] += lens(dx, dy, dz);
	}

	public void reactIter(int index) {
		int x = x(index);
		int y = y(index);
		int z = z(index);

		BlockState bs = getBs(x, y, z);
		if (BFUtils.isAir(bs)) return;
		
		BlockPos pos = new BlockPos(x + (this.x << 4), y + (this.y << 4), z + (this.z << 4));
		BlockPhysicsData dat = BFUtils.getParam(bs.getBlock(), pos, exp.world);
		
		if (dat.falling || dat.fragile) {
			float vp = dp[index];
			float s = dat.strength / 5;
			if (vp > s) {
				float k = 1f / 5;
				float max = 5;
				
				float xd = Mth.clamp(vx[index] * k, -max, max);
				float yd = Mth.clamp(vy[index] * k, -max, max);
				float zd = Mth.clamp(vz[index] * k, -max, max);

				float rem = (vp - s) / vp;
				vx[index] *= rem;
				vy[index] *= rem;
				vz[index] *= rem;

				// Offload block destruction and entity instantiation to Main Thread
				Runnable task = () -> {
					if (exp.world.getBlockState(pos).isAir()) return;

					exp.world.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);

					AdvancedFallingBlockEntity afe = new AdvancedFallingBlockEntity(
						exp.world, 
						x + (this.x << 4) + .5,
						y + (this.y << 4), 
						z + (this.z << 4) + .5, 
						bs
					);
					afe.setDeltaMovement(xd, yd, zd);
					BlockUpdataer.addEntity(afe);
				};

				if (!exp.world.isClientSide() && exp.world.getServer() != null && !exp.world.getServer().isSameThread()) {
					exp.world.getServer().execute(task);
				} else {
					task.run();
				}

			} else {
				vx[index] = 0;
				vy[index] = 0;
				vz[index] = 0;
			}
		} else {
			vx[index] = 0;
			vy[index] = 0;
			vz[index] = 0;
		}
	}

	private BlockState getBs(int x, int y, int z) {
		BlockPos pos = new BlockPos(x + (this.x << 4), y + (this.y << 4), z + (this.z << 4));
		return exp.reader.getBlockState(pos);
	}

	public static long byBlockPos(int x, int y, int z) {
		return SectionPos.asLong(x >> 4, y >> 4, z >> 4);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		} else if (obj instanceof EFChunk) {
			EFChunk e2 = (EFChunk) obj;
			return x == e2.x && y == e2.y && z == e2.z;
		}
		return false;
	}

	private static float lens(float vx, float vy, float vz) {
		return (float) Math.sqrt((vx * vx) + (vy * vy) + (vz * vz));
	}
}