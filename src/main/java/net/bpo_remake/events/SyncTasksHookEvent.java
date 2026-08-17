package net.bpo_remake.events;

import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.eventbus.api.Event;

public class SyncTasksHookEvent extends Event {

	public final ProfilerFiller profiler;

	public SyncTasksHookEvent(ProfilerFiller profiler) {
		this.profiler = profiler;
	}
	
}