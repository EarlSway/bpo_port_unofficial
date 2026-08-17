package net.bpo_remake.multithreading;

import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.bpo_remake.BPO_Remake_Config;
import net.bpo_remake.events.SyncTasksHookEvent;
import net.bpo_remake.util.blockupdate.WWSGlobal;

public class MTHooks {
    public static final AtomicInteger COUNTS = new AtomicInteger(0);
    public static volatile int TIME = 0;

    public static void afterLevelsTick(ProfilerFiller profiler, MinecraftServer server) {       
        // 1. Replaced startSection with push
        profiler.push("SKDS Hooks");

        //WWSGlobal.tickPreMTH();
        
        TIME = BPO_Remake_Config.COMMON.timeoutCutoff.get();
        COUNTS.set(BPO_Remake_Config.COMMON.minBlockUpdates.get());

        MinecraftForge.EVENT_BUS.post(new SyncTasksHookEvent(profiler));

        try {
            ThreadProvider.waitForStop();
        } catch (Exception e) {
            e.printStackTrace();
        }
        WWSGlobal.tickPostMTH();
        
        // 2. Replaced endSection with pop
        profiler.pop();
    }
}