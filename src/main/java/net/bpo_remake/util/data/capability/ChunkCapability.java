package net.bpo_remake.util.data.capability;

import net.minecraft.resources.ResourceLocation; // 1. Updated 1.20.1 package
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.bpo_remake.BPO_Remake;

public class ChunkCapability {
    
    // 2. Replaced @CapabilityInject with the new CapabilityToken structure
    public static final Capability<ChunkCapabilityData> CAPABILITY = 
            CapabilityManager.get(new CapabilityToken<>() {});
            
    public static final ResourceLocation KEY = new ResourceLocation(BPO_Remake.MOD_ID, "csad");
    
}