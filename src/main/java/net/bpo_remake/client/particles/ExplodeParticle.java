package net.bpo_remake.client.particles;

import java.util.BitSet;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.phys.AABB;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.bpo_remake.network.ExplosionPacket;
import net.bpo_remake.util.IndexedCord4B;

@OnlyIn(Dist.CLIENT)
public class ExplodeParticle extends TextureSheetParticle {

	Data[] datArray = null;

	static final Minecraft mc = Minecraft.getInstance();

	protected ExplodeParticle(ClientLevel world, double x, double y, double z, double motionX, double motionY,
			double motionZ) {
		super(world, x, y, z);
		this.lifetime = 1;
		this.xd = motionX;
		this.yd = motionY;
		this.zd = motionZ;
		setBoundingBox(new AABB(x, y, z, x + 16, y + 16, z + 16));
	}

	@Override
	public float getQuadSize(float scaleFactor) {
		return .6f;
	}

	@Override
	public void move(double x, double y, double z) {
	}

	@Override
	public void tick() {
		this.xo = this.x;
		this.yo = this.y;
		this.zo = this.z;
		if (this.age++ >= this.lifetime) {
			this.remove();
		}
	}

	private void renderSingle(VertexConsumer buffer, Camera renderInfo, float x, float y, float z) {
		Vector3f[] avector3f = new Vector3f[] { 
			new Vector3f(-1.0F, -1.0F, 0.0F), 
			new Vector3f(-1.0F, 1.0F, 0.0F),
			new Vector3f(1.0F, 1.0F, 0.0F), 
			new Vector3f(1.0F, -1.0F, 0.0F) 
		};
		float f4 = this.getQuadSize(0);
		Quaternionf quaternion = renderInfo.rotation();
		
		for (int i = 0; i < 4; ++i) {
			Vector3f vector3f = avector3f[i];
			vector3f.rotate(quaternion);
			vector3f.mul(f4);
			vector3f.add(x, y, z);
		}
		
		float f7 = this.getU0();
		float f8 = this.getU1();
		float f5 = this.getV0();
		float f6 = this.getV1();
		int j = 255;

		buffer.vertex((double) avector3f[0].x(), (double) avector3f[0].y(), (double) avector3f[0].z())
				.uv(f8, f6)
				.color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(j)
				.endVertex();
		buffer.vertex((double) avector3f[1].x(), (double) avector3f[1].y(), (double) avector3f[1].z())
				.uv(f8, f5)
				.color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(j)
				.endVertex();
		buffer.vertex((double) avector3f[2].x(), (double) avector3f[2].y(), (double) avector3f[2].z())
				.uv(f7, f5)
				.color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(j)
				.endVertex();
		buffer.vertex((double) avector3f[3].x(), (double) avector3f[3].y(), (double) avector3f[3].z())
				.uv(f7, f6)
				.color(this.rCol, this.gCol, this.bCol, this.alpha).uv2(j)
				.endVertex();
	}

	@Override
	public boolean shouldCull() {
		return true;
	}

	@Override
	public void render(VertexConsumer buffer, Camera renderInfo, float partialTicks) {
		if (datArray != null) {
			Vec3 cam = renderInfo.getPosition();

			int partialInt = (int) (datArray.length * partialTicks);
			float partialSmall = (datArray.length * partialTicks) - partialInt;
			float vc = 0.45f * partialSmall;
			Data d = datArray[partialInt];

			int n = 0;
			int index = -1;
			while ((index = d.cords.nextSetBit(index + 1)) != -1) {
				float x = IndexedCord4B.x(index) + (float) (this.x - cam.x);
				float y = IndexedCord4B.y(index) + (float) (this.y - cam.y);
				float z = IndexedCord4B.z(index) + (float) (this.z - cam.z);

				float vx = vc * d.data[n + 0] / 127;
				float vy = vc * d.data[n + 1] / 127;
				float vz = vc * d.data[n + 2] / 127;
				n += 3;

				renderSingle(buffer, renderInfo, x + vx, y + vy, z + vz);
			}

		} else {
			Vec3 vector3d = renderInfo.getPosition();
			float x = (float) (Mth.lerp((double) partialTicks, this.xo, this.x) - vector3d.x());
			float y = (float) (Mth.lerp((double) partialTicks, this.yo, this.y) - vector3d.y());
			float z = (float) (Mth.lerp((double) partialTicks, this.zo, this.z) - vector3d.z());
			
			renderSingle(buffer, renderInfo, x, y, z);
		}
	}

	public static void spawnParticles(ClientLevel world, ExplosionPacket packet) {
		Runnable task = () -> {
			if (ExplodeParticleFactory.instance == null) return;

			int x = packet.x << 4;
			int y = packet.y << 4;
			int z = packet.z << 4;

			ExplodeParticle p = ExplodeParticleFactory.instance.createParticle(null, world, x, y, z, 0, 0, 0);

			p.datArray = new Data[packet.steps];

			for (int i = 0; i < packet.steps; i++) {
				packet.readStep();
				p.datArray[i] = new Data();
				p.datArray[i].cords = packet.cords;
				p.datArray[i].data = packet.data;
			}

			mc.particleEngine.add(p);
		};

		if (!mc.isSameThread()) {
			mc.execute(task);
		} else {
			task.run();
		}
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
	}

	public static class ExplodeParticleFactory implements ParticleProvider<SimpleParticleType> {
		public final SpriteSet sprite;

		public static ExplodeParticleFactory instance;

		public ExplodeParticleFactory(SpriteSet sprite) {
			this.sprite = sprite;
			instance = this;
		}

		@Override
		public ExplodeParticle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z,
				double xSpeed, double ySpeed, double zSpeed) {
			ExplodeParticle particle = new ExplodeParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed);
			particle.pickSprite(this.sprite);
			particle.setAlpha(0.50F);
			return particle;
		}
	}

	private static class Data { 
		byte[] data;
		BitSet cords;
	}
}