package net.bpo_remake.util.blockupdate;

import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

public class BlockUpdataer {

	private static final ConcurrentLinkedQueue<Entity> entitiesToAdd = new ConcurrentLinkedQueue<>();

	public static void tick(boolean in) {
		if (in) {
			addEntities();
		}
	}

	public static void onLevelLoad(Level w) {
		entitiesToAdd.clear(); // Clear leftovers on world load/dimension change
	}

	public static void onLevelUnload(Level w) {
		addEntities(); // Flush remaining entities before unload
		entitiesToAdd.clear();
	}

	private static void addEntities() {
		Entity e;	 
		while ((e = entitiesToAdd.poll()) != null) {
			if (e.level() != null && !e.level().isClientSide()) {
				e.level().addFreshEntity(e);
			}
		}
	}

	/**
	 * Thread-safe entity adder. Direct add if on Main Thread, queued if on Worker Thread.
	 */
	public static void addEntity(Entity e) {
		if (e == null) return;
		
		Level level = e.level();
		if (level != null && !level.isClientSide()) {
			if (level.getServer() != null && level.getServer().isSameThread()) {
				level.addFreshEntity(e);
			} else {
				entitiesToAdd.add(e);
			}
		}
	}
}