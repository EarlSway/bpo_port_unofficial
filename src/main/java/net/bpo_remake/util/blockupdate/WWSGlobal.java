package net.bpo_remake.util.blockupdate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.netty.util.internal.ConcurrentSet;
import net.minecraft.world.entity.player.Player;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.bpo_remake.api.IWWS;
import net.bpo_remake.api.ILevelExtended;
import net.bpo_remake.api.multithreading.ITaskRunnable;
import net.bpo_remake.events.OnWWSAttachEvent;
import net.bpo_remake.util.Class2InstanceMap;
import net.bpo_remake.util.data.ChunkSectionAdditionalData;

public class WWSGlobal {

	private static List<WWSGlobal> INSTANCES = new ArrayList<>();
	public final Level world;
	private Set<BlockPos> players = new HashSet<>();
	private Class2InstanceMap<IWWS> WWS = new Class2InstanceMap<>();

	private ConcurrentSet<Long> banPos = new ConcurrentSet<>();
	private ConcurrentSet<Long> banPosOld = new ConcurrentSet<>();

	public WWSGlobal(Level w) {
		world = w;
		MinecraftForge.EVENT_BUS.post(new OnWWSAttachEvent(w, this));
		INSTANCES.add(this);
	}

	public static WWSGlobal get(Level world) {
		return ((ILevelExtended) world).getWWS();
	}

	private void bpClean() {
		banPos.removeAll(banPosOld);

		banPosOld.clear();
		banPosOld.addAll(banPos);
	}

	public void addWWS(IWWS wws) {
		WWS.put(wws);
	}

	public void stop() {
		WWS.iterate(wws -> wws.close());
	}

	public void tickIn() {
		updatePlayers();
		bpClean();
		WWS.iterate(wws -> wws.tickIn());
	}

	public void tickOut() {
		WWS.iterate(wws -> wws.tickOut());
		/*
		if (!world.isClientSide) {
			ServerChunkCache serverChunkProvider = (ServerChunkCache) world.getChunkProvider();
			for (ChunkHolder holder : ((ChunkManagerMixin) serverChunkProvider.chunkManager).getLoadedChunks()) {
				if (holder != null) {
					LevelChunk chunk = holder.getChunkIfComplete();
					if (chunk != null) {
						for (LevelChunkSection section : chunk.getSections()) {
							if (section != null) {
								ChunkSectionAdditionalData.getFromSection(section).tick();
							}
						}
					}
				}
			}
		}
		//*/
	}

	private void updatePlayers() {
		List<? extends Player> playersss = world.players();
		Set<BlockPos> np = new HashSet<>();
		for (Player p : playersss) {
			BlockPos pos = p.blockPosition();
			np.add(pos);
		}
		players = np;
	}

	public double getSqDistToNBP(BlockPos pos) {
		double dist = 1.0E20;
		for (BlockPos pos2 : players) {
			double dx = (pos.getX() - pos2.getX());
			double dz = (pos.getZ() - pos2.getZ());
			dist = Math.min(dist, (dx * dx) + (dz * dz));
		}
		return dist;
		//return 1;
	}

	public <T extends IWWS> T getTyped(Class<T> type) {
		return WWS.get(type);
	}

	public void unloadLevel(Level w) {
		INSTANCES.remove(this);
		stop();
	}

	public boolean unbanPos(long pos) {
		return banPos.remove(pos);
	}

	public boolean banPos(long pos) {
		boolean ss = banPos.add(pos);
		return ss;
	}

	public boolean isPosReady(long pos) {
		return !banPos.contains(pos);
	}

	public static void tickPostMTH() {
		INSTANCES.forEach(wwsg -> {
			wwsg.WWS.iterate(w -> w.tickPostMTH());
		});
	}

	public static void tickPreMTH() {
		INSTANCES.forEach(wwsg -> {
			wwsg.WWS.iterate(w -> w.tickPreMTH());
		});
	}

	public static class TickSectionTask implements ITaskRunnable {

		private final ChunkSectionAdditionalData csad;

		public TickSectionTask(ChunkSectionAdditionalData csad) {
			this.csad = csad;
		}

		@Override
		public void run() {
			csad.tick();
		}

		@Override
		public boolean revoke(Level w) {
			return false;
		}

		@Override
		public double getPriority() {
			return -1E6;
		}

		@Override
		public int getSubPriority() {
			return 0;
		}

	}
}