package net.bpo_remake.blockphysics;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.ConcurrentSkipListSet;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.server.level.ServerLevel;
import net.bpo_remake.BPO_Remake_Config;
import net.bpo_remake.blockphysics.explosion.EFChunk;
import net.bpo_remake.entity.AdvancedFallingBlockEntity;
import net.bpo_remake.util.collision.CollisionMap;
import net.bpo_remake.BPO_Remake_Events;
import net.bpo_remake.api.IWWS;
import net.bpo_remake.api.ILevelExtended;
import net.bpo_remake.api.multithreading.ITaskRunnable;
import net.bpo_remake.multithreading.MTHooks;
import net.bpo_remake.multithreading.ThreadProvider;
import net.bpo_remake.util.blockupdate.WWSGlobal;

public class WWS implements IWWS {

	public final WWSGlobal glob;
	public final ServerLevel world;

	public final boolean inBlacklist;

	public final CollisionMap collisionMap;

	public static final int EX_STEPS = 5;

	public static int E_COUNT = 0;

	private ConcurrentHashMap<BFTask, Integer> delayedTasks = new ConcurrentHashMap<>();
	private static ConcurrentSkipListSet<BFTask> TASKS = new ConcurrentSkipListSet<>(WWS::compare);
	private static int T_COUNT = 0;
	private static ConcurrentLinkedQueue<AdvancedFallingBlockEntity> AFBETasks = new ConcurrentLinkedQueue<>();

	public final ConcurrentSkipListMap<Long, EFChunk> explosionMap = new ConcurrentSkipListMap<>(Long::compare);
	//public final Long2ObjectRBTreeMap<EFChunk> explosionMap = new Long2ObjectRBTreeMap<>();

	// TODO
	//public final ConcurrentLinkedQueue<CustomExplosion> explosions = new ConcurrentLinkedQueue<>();

	public WWS(ServerLevel w, WWSGlobal owner) {
		world = w; // No need to cast if w is already a ServerLevel!
		String dimId = world.dimension().location().toString(); // 1.20.1 method call
		inBlacklist = BPO_Remake_Config.MAIN.dimensionBlacklist.contains(dimId);
		glob = owner;
		collisionMap = new CollisionMap(this);
	}

	public static int compare(BFTask k1, BFTask k2) {
		if (k1.pos == k2.pos && k1.owner == k2.owner) {
			return 0;
		}
		double dcomp = (k1.getPriority() - k2.getPriority());
		int comp = (int) dcomp;
		if (comp == 0) {
			comp = dcomp > 0 ? 1 : -1;
		}
		return comp;
	}

	
	public boolean iterateExplosions() {
		
		explosionMap.forEach((i, c) -> {
			c.emptyLife++;
			c.tickA();
		});
		explosionMap.forEach((i, c) -> {
			c.tickB();
		});
		explosionMap.forEach((i, c) -> {
			c.swap();
		});
		//if (false)
		explosionMap.entrySet().removeIf((e) -> e.getValue().isEmpty());
		return !explosionMap.isEmpty();
	}

	public static ITaskRunnable nextTask(int i) {
		if (i > 15 || E_COUNT > BPO_Remake_Config.MAIN.maxFallingBlocks) {
			return null;
		}
		if (MTHooks.COUNTS.get() > 0 || BPO_Remake_Events.getRemainingTickTimeMilis() > MTHooks.TIME) {
			MTHooks.COUNTS.decrementAndGet();
			BFTask task;
			while ((task = TASKS.pollFirst()) != null) {
				// System.out.println(tested);
				task.worker = i;
				T_COUNT--;
				return task;
			}
		}
		return null;
	}

	public static ITaskRunnable nextETask(int i) {
		if (i > 15) {
			return null;
		}

		AdvancedFallingBlockEntity e;
		if ((e = AFBETasks.poll()) != null) {
			E_COUNT++;
			return new ETask(e);
		}

		return null;
	}

	public static void tickEntity(Entity e) {
		if (e instanceof LivingEntity) {
			WWS wws = (WWS) ((ILevelExtended) e.level()).getWWS().getTyped(WWS.class);
			wws.collisionMap.addEntity(e);
		}
	}

	public static void afterEntityTick() {
		ThreadProvider.doSyncFork(WWS::nextETask);
		try {
			ThreadProvider.waitForStop();
		} catch (Exception ex) {
			ex.printStackTrace();
		}

	}

	public static void pushAFBT(AdvancedFallingBlockEntity e) {
		AFBETasks.add(e);
	}

	public static void pushTask(BFTask task) {
		if (T_COUNT++ > BPO_Remake_Config.MAIN.maxQueueLen) {
			return;
		}
		TASKS.add(task);
	}

	public static void pushDelaydedTask(BFTask task, int time) {
		if (time > 0) {
			task.owner.delayedTasks.put(task, time);
		} else {
			TASKS.add(task);
		}
	}

	private void tickDT() {
		delayedTasks.forEach((task, time) -> {
			time--;
			if (time > 0) {
				delayedTasks.put(task, time);
			} else {
				TASKS.add(task);
				delayedTasks.remove(task);
			}
		});
	}

	public static void tickServerIn() {
		E_COUNT = 0;
		T_COUNT = TASKS.size();
	}

	// =========== Override ==========

	@Override
	public void tickIn() {
		collisionMap.tick();
		tickDT();		
		int i = EX_STEPS;
		do {
			i--;
			if (!iterateExplosions()) {
				return;
			}
		} while (i > 0);
		
		explosionMap.entrySet().forEach(e -> {
			e.getValue().reset();
		});

	}

	@Override
	public void tickOut() {
	}

	@Override
	public void close() {
		TASKS.forEach(t -> t.revoke(world));
		TASKS.clear();
	}

	@Override
	public WWSGlobal getG() {
		return glob;
	}

	@Override
	public void tickPostMTH() {
	}

	@Override
	public void tickPreMTH() {
	}
}