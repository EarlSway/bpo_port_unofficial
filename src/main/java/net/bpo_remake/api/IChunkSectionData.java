package net.bpo_remake.api;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.bpo_remake.util.SKDSUtils;

public interface IChunkSectionData {

	public void serialize(CompoundTag nbt);
	public void deserialize(CompoundTag nbt);

	public SKDSUtils.Side getSide();

	public int getSize();
	
	public default void tick() {}
	public default void onUnload() {}
	public default void read(FriendlyByteBuf buff) {}
	public default void write(FriendlyByteBuf buff) {}
	
}