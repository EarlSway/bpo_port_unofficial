package net.bpo_remake.network;

import net.bpo_remake.events.PacketRegistryEvent;

public class Packets {
	public static void reg(PacketRegistryEvent e) {		
		e.registerPacket(DebugPacket.class, DebugPacket::encoder, DebugPacket::new, DebugPacket::handle);
		e.registerPacket(ExplosionPacket.class, ExplosionPacket::encoder, ExplosionPacket::new, ExplosionPacket::handle);
	}
}