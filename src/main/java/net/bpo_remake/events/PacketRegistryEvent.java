package net.bpo_remake.events;

import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.fml.event.IModBusEvent;

public class PacketRegistryEvent extends Event implements IModBusEvent {

	private final SimpleChannel channel;
	private int id;

	public PacketRegistryEvent(SimpleChannel channel, int id) {
		this.id = id;
		this.channel = channel;
	}
	
	public <MSG> void registerPacket(Class<MSG> type, BiConsumer<MSG, FriendlyByteBuf> encoder, Function<FriendlyByteBuf, MSG> decoder, BiConsumer<MSG, Supplier<NetworkEvent.Context>> consumer) {
		channel.registerMessage(id++, type, encoder, decoder, consumer);
	}
}