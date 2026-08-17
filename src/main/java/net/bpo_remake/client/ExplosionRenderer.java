package net.bpo_remake.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.bpo_remake.network.ExplosionPacket;

public class ExplosionRenderer {

	public final int x, y, z;

	public byte[] elements;
	public int steps;

	public ExplosionRenderer(int x, int y, int z) {
		this.x = x;
		this.y = y;
		this.z = z;
	}

	public void render(PoseStack matrixStack, float partialTicks) {

	}

	public void handlePacket(ExplosionPacket packet) {

	}
}
