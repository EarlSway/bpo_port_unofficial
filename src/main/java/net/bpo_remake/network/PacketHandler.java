package net.bpo_remake.network;

import java.util.Collection;

import net.minecraft.world.entity.player.Player;
import net.minecraft.server.players.PlayerList;			
import net.minecraft.resources.ResourceLocation;					
import net.minecraftforge.fml.ModLoader;
import net.minecraftforge.network.NetworkRegistry;		
import net.minecraftforge.network.PacketDistributor;	
import net.minecraftforge.network.simple.SimpleChannel;	
import net.minecraft.network.FriendlyByteBuf;
import net.bpo_remake.BPO_Remake;
import net.bpo_remake.events.PacketRegistryEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ResourceLocationPattern;

public class PacketHandler {
	private static final String PROTOCOL_VERSION = "1";
	private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
			new ResourceLocation(BPO_Remake.MOD_ID, "network"), () -> PROTOCOL_VERSION, PROTOCOL_VERSION::equals,
			PROTOCOL_VERSION::equals);

	public static void send(Collection<ServerPlayer> players, Object message) {
		for (ServerPlayer player : players) {
			send(player, message);
		}
	}

	public static void send(Player player, Object message) {
		if (player instanceof ServerPlayer) {
			CHANNEL.send(PacketDistributor.PLAYER.with(() -> (ServerPlayer) player), message);
		}
	}

	public static void sendToServer(Object message) {
		CHANNEL.sendToServer(message);
	}

	public static SimpleChannel get() {
		return CHANNEL;
	}

	public static void init() {
		int id = 0;
		PacketRegistryEvent event = new PacketRegistryEvent(CHANNEL, id);
		event.registerPacket(DebugPacket.class, DebugPacket::encoder, DebugPacket::decoder, DebugPacket::handle);
		ModLoader.get().postEvent(new PacketRegistryEvent(CHANNEL, id));
	}
}