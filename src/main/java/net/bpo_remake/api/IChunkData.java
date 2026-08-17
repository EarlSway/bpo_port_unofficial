package net.bpo_remake.api;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf; // Renamed from FriendlyByteBuf
import net.bpo_remake.util.SKDSUtils;

public interface IChunkData {

    public void serialize(CompoundTag nbt);
    public void deserialize(CompoundTag nbt);

    public SKDSUtils.Side getSide();

    public int getSize();
    
    public default void tick() {}
    public default void onUnload() {}
    public default void read(FriendlyByteBuf buff) {} // Updated parameter
    public default void write(FriendlyByteBuf buff) {} // Updated parameter
    
}