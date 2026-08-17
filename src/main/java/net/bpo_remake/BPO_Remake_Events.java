package net.bpo_remake;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.ChunkWatchEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.bpo_remake.api.ILevelExtended;
import net.bpo_remake.blockphysics.WWS;
import net.bpo_remake.blockphysics.explosion.ExplosionPlug;
import net.bpo_remake.network.Packets;
import net.bpo_remake.util.Interface.IExplosionMix;
import net.bpo_remake.util.pars.JCRUFeature;
import net.bpo_remake.util.pars.JCRUPhys;
import net.bpo_remake.util.BlockLister;
import net.bpo_remake.events.OnWWSAttachEvent;
import net.bpo_remake.events.PacketRegistryEvent;
import net.bpo_remake.events.SyncTasksHookEvent;
import net.bpo_remake.multithreading.ThreadProvider;
import net.bpo_remake.util.blockupdate.BlockUpdataer;
import net.bpo_remake.util.blockupdate.WWSGlobal;
import net.bpo_remake.util.configs.UniversalJsonReader;
import net.bpo_remake.util.data.capability.ChunkCapability;
import net.bpo_remake.util.data.capability.ChunkCapabilityData;






public class BPO_Remake_Events {

    public static MinecraftServer serverInstance = null;

    private static long inTickTime = System.nanoTime();
    private static int lastTickTime = 0;

    @SubscribeEvent
    public void onChunkLoad(ChunkEvent.Load e) {
        // Safe check: ProtoChunks generated during worldgen will crash if cast to LevelChunk
        if (!(e.getChunk() instanceof LevelChunk chunk)) {
            return;
        }

        /*
        if (!e.getLevel().isClientSide()) {
            ChunkPos cp = chunk.getPos();
            Optional<ChunkCapabilityData> op = ChunkCapabilityData.getCap(chunk);
            if (op.isPresent()) {
                CSDLoadPacket packet = new CSDLoadPacket(op.get(), cp.x, cp.z);
                ServerChunkCache scp = (ServerChunkCache) e.getLevel().getChunkSource();
                scp.chunkMap.getPlayers(cp, false).forEach(p -> PacketHandler.send(p, packet));
            }
        } else {
            ChunkPos cp = chunk.getPos();
            ByteBuf buff;
            if ((buff = ChunkCapabilityData.WATCHED_C.get(cp.asLong())) != null) {
                ChunkCapabilityData.apply(chunk, d -> d.load(buff));
            }
        }
        */
    }

	@SubscribeEvent
	public void onChunkUnload(ChunkEvent.Unload e) {
		//if (e.getLevel().isClientSide()) {
		//	ChunkPos cp = e.getChunk().getPos();
		//	ChunkCapabilityData.WATCHED_C.remove(cp.asLong());
		//}
	}

	@SubscribeEvent
	public void onChunkWatch(ChunkWatchEvent.Watch e) {
		//ChunkPos cp = e.getPos();
		//LevelChunk chunk = (LevelChunk) e.getLevel().getChunkProvider().getChunkNow(cp.x, cp.z);
		//if (chunk != null && !chunk.isEmpty()) {
		//	Optional<ChunkCapabilityData> op = ChunkCapabilityData.getCap(chunk);
		//	if (op.isPresent()) {
		//		CSDLoadPacket packet = new CSDLoadPacket(op.get(), cp.x, cp.z);
		//		PacketHandler.send(e.getPlayer(), packet);
		//	}
		//}
	}


	@SubscribeEvent
    public void attachCCap(AttachCapabilitiesEvent<LevelChunk> e) {
        e.addCapability(ChunkCapability.KEY, new ChunkCapabilityData(e.getObject()));
    }





	@SubscribeEvent
	public static void registerCaps(RegisterCapabilitiesEvent event) {
		event.register(ChunkCapabilityData.class);
	}


	@SubscribeEvent
	public void tick(LevelTickEvent event) {

		boolean in = event.phase == Phase.START;
		Level w = event.level;
		if (in) {
			WWSGlobal wwsg = ((ILevelExtended) w).getWWS();
			wwsg.tickIn();

		}
		if (!in) {
			WWSGlobal wwsg = ((ILevelExtended) w).getWWS();
			wwsg.tickOut();
			lastTickTime = (int) (System.nanoTime() - inTickTime);
		}
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void tick(ServerTickEvent event) {
		boolean in = event.phase == Phase.START;
		if (in) {
			inTickTime = System.nanoTime();
		}
		BlockUpdataer.tick(in);
		if (!in) {
			lastTickTime = (int) (System.nanoTime() - inTickTime);
		}
	}

	@SubscribeEvent
    public void addReloadListenerEvent(AddReloadListenerEvent e) {
        UniversalJsonReader.DATA_PACK_RREGISTRIES = e.getServerResources();
    }

	@SubscribeEvent
	public static void onAddReloadListeners(AddReloadListenerEvent event) {
		event.addListener(new SimplePreparableReloadListener<Void>() {
			@Override
			protected Void prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
				return null;
			}

			@Override
			protected void apply(Void Object, ResourceManager resourceManager, ProfilerFiller profiler) {
				JCRUPhys.loadFromData(resourceManager);
				JCRUFeature.loadFromData(resourceManager);
			}
		});
	}


	@SubscribeEvent
    public void onServerStart(ServerStartedEvent e) {
        if (e.getServer() != null) {
            BPO_Remake.SERVER = e.getServer();
            serverInstance = e.getServer();
            BlockLister.dumpAllRegisteredTags();
        	BlockLister.dumpAllRegisteredBlocks();
        }
    }




	public static int getLastTickTime() {
		return lastTickTime;
	}

	public static int getRemainingTickTimeNanos() {
		return 50_000_000 - (int) (System.nanoTime() - inTickTime);
	}

	public static int getRemainingTickTimeMicros() {
		return getRemainingTickTimeNanos() / 1000;
	}

	public static int getRemainingTickTimeMilis() {
		return getRemainingTickTimeNanos() / 1000_000;
	}



	@SubscribeEvent
    public void onWorldUnload(LevelEvent.Unload e) {
        if (e.getLevel() instanceof Level w) {
            BlockUpdataer.onLevelUnload(w);
        }
    }

    @SubscribeEvent
    public void onLevelLoad(LevelEvent.Load e) {
        if (e.getLevel() instanceof Level w) {
            ((ILevelExtended) w).addWWS();
            BlockUpdataer.onLevelLoad(w);
        }
    }


	public void onPacketReg(PacketRegistryEvent e) {
		Packets.reg(e);
	}

	public void onConfigL(net.minecraftforge.fml.event.config.ModConfigEvent.Loading event) {
		BPO_Remake_Config.cash();
	}

	public void onConfigR(net.minecraftforge.fml.event.config.ModConfigEvent.Reloading event) {
		BPO_Remake_Config.cash();
	}

	@SubscribeEvent
    public void onWWSAttach(OnWWSAttachEvent e) {
        WWSGlobal wwsg = e.getWWS();
        Level w = e.getLevel();
        if (w.isClientSide()) { // Changed from isClientSide

        } else {
            WWS w1 = new WWS((ServerLevel) w, wwsg);
            wwsg.addWWS(w1);
        }
    }



	@SubscribeEvent
    public void onTagsUpdated(TagsUpdatedEvent e) { 
        JCRUPhys.loadFromConfig();
        JCRUPhys.loadFromData();
        JCRUFeature.loadFromConfig();
        JCRUFeature.loadFromData();
    }

	@SubscribeEvent
	public void onSyncMTHook(SyncTasksHookEvent e) {
		ThreadProvider.doSyncFork(WWS::nextTask);
	}

	@SubscribeEvent
	public void onServerStartTick(ServerTickEvent e) {
		if (e.phase == Phase.START) {
			WWS.tickServerIn();
		}
	}

	@SubscribeEvent
	public void onExplode(ExplosionEvent.Start e) {
	}

	@SubscribeEvent
	public void onExplode0(ExplosionEvent.Detonate e) {
		Level world = e.getLevel();
		Explosion ex = e.getExplosion();
		ExplosionPlug ep = new ExplosionPlug(world, ex.getPosition(), ((IExplosionMix) ex).getPower(), ex);
		ep.explode();
	}


}