package net.bpo_remake;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.bpo_remake.network.PacketHandler;
import net.bpo_remake.registry.DataSerialize;
import net.bpo_remake.registry.Entities;
import net.bpo_remake.registry.ParticleTypesReg;
import net.bpo_remake.util.data.ChunkData;
import net.bpo_remake.util.SKDSUtils.Side;
import net.bpo_remake.util.data.ChunkSectionAdditionalData;
import net.minecraftforge.eventbus.api.IEventBus;

@Mod(BPO_Remake.MOD_ID)
public class BPO_Remake {

    public static final String MOD_ID = "bpo_remake";
    public static final String MOD_NAME = "Block Physics Overhaul Remake";

    public static MinecraftServer SERVER = null;

    private static boolean hasWPO = false;

    public static final Logger LOGGER = LogManager.getFormatterLogger(MOD_NAME);

    public static BPO_Remake_Events EVENTS = new BPO_Remake_Events();

    public BPO_Remake(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();
        
        // Mod lifecycle events
        modEventBus.addListener(this::setup);
        modEventBus.addListener(EVENTS::onPacketReg);
        modEventBus.addListener(EVENTS::onConfigL);
        modEventBus.addListener(EVENTS::onConfigR);

        // Game world/server events bus
        MinecraftForge.EVENT_BUS.register(EVENTS); // Cleaned up the double registration!
        MinecraftForge.EVENT_BUS.register(this);
    
        // Initialize config and registries
        BPO_Remake_Config.init();
        DataSerialize.register();
        Entities.register();
        ParticleTypesReg.register();
    }

    public static boolean hasWPO() {
        return hasWPO;
    }
    
    private void setup(final FMLCommonSetupEvent event) {
        PacketHandler.init();
        //CapabilityProvider.init();

        hasWPO = ModList.get().getModObjectById("wpo").isPresent();
        ChunkSectionAdditionalData.register(ChunkData::new, Side.SERVER);
    }
}