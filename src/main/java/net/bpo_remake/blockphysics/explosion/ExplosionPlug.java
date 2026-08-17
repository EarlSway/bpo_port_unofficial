package net.bpo_remake.blockphysics.explosion;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.tags.BlockTags;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.bpo_remake.blockphysics.BlockPhysicsData;
import net.bpo_remake.blockphysics.FeatureContainer;
import net.bpo_remake.blockphysics.features.TransformFeature;
import net.bpo_remake.entity.AdvancedFallingBlockEntity;
import net.bpo_remake.util.BFUtils;
import net.bpo_remake.util.blockupdate.BlockUpdataer;

public class ExplosionPlug {

	public final float power;
	public final Vec3 pos;
	public final Level world;
	public final Explosion explosion;

	public ExplosionPlug(Level world, Vec3 pos, float power, Explosion explosion) {
		this.world = world;
		this.pos = pos;
		this.power = power;
		this.explosion = explosion;
	}

	public void explode() {
		AdvancedFallingBlockEntity.DisplacementContext sharedContext = 
				new AdvancedFallingBlockEntity.DisplacementContext();

		boolean nearFireOrLava = isNearFireOrLava(BlockPos.containing(pos));
		for (BlockPos bp : explosion.getToBlow()) {
			BlockState bs = world.getBlockState(bp);
			if (bs.isAir() || bs.getBlock() instanceof LiquidBlock) {
				continue;
			}
			destroyBlock(bp, bs, sharedContext, nearFireOrLava);
		}
		explosion.getToBlow().clear();
	}

	private boolean isNearFireOrLava(BlockPos center) {
		for (Direction dir : Direction.values()) {
			BlockState state = world.getBlockState(center.relative(dir));
			if (state.is(BlockTags.FIRE) || state.is(Blocks.LAVA) || state.is(Blocks.FIRE)) {
				return true;
			}
		}
		return false;
	}

	public void destroyBlock(BlockPos bp, BlockState bs, AdvancedFallingBlockEntity.DisplacementContext context, boolean forceFire) {
		// 1. Off-thread parameter lookups & physics calculations (Multicore!)
		BlockPhysicsData dat = BFUtils.getParam(bs.getBlock(), bp, world);
		FeatureContainer fc = BFUtils.getFeatures(bs.getBlock());

		// Handling TNT off-thread vs main thread
		if (fc.contains(FeatureContainer.Type.TNT)) {
			if (!world.isClientSide() && world.getServer() != null && !world.getServer().isSameThread()) {
				world.getServer().execute(() -> bs.onBlockExploded(world, bp, explosion));
			} else {
				bs.onBlockExploded(world, bp, explosion);
			}
			return;
		}

		boolean blockTouchingFire = forceFire || isNearFireOrLava(bp);
		TransformFeature trf = fc.get(FeatureContainer.Type.TRANSFORM);
		BlockState finalBs = (trf != TransformFeature.EMPTY) ? trf.expState : bs;

		// 2. Main thread state modification & entity spawn task
		Runnable task = () -> {
			if (world.getBlockState(bp).isAir()) return;

			if (dat.fragile && (!dat.falling || dat.strength <= 25)) {
				world.setBlock(bp, Blocks.AIR.defaultBlockState(), 2);
				return;
			}

			world.setBlock(bp, Blocks.AIR.defaultBlockState(), 2);

			AdvancedFallingBlockEntity e = new AdvancedFallingBlockEntity(
				world, 
				bp.getX() + 0.5, 
				bp.getY(), 
				bp.getZ() + 0.5, 
				finalBs
			);
			
			e.setDisplacementContext(context);

			if (blockTouchingFire) {
				e.setSecondsOnFire(8);
			}

			e.fallTime = -5;
			
			Vec3 delta = e.position().subtract(pos);
			float m = 2.0f; 
			float mass = Math.max(e.pars != null ? e.pars.mass : 1000f, 100f);
			
			Vec3 motion = delta.normalize().scale((power / 4f) * m * 200f / mass);
			if (motion.length() > m) {
				motion = motion.normalize().scale(m);
			}
			
			e.setDeltaMovement(motion);
			BlockUpdataer.addEntity(e); // Thread-safe add
		};

		if (!world.isClientSide() && world.getServer() != null && !world.getServer().isSameThread()) {
			world.getServer().execute(task);
		} else {
			task.run();
		}
	}
}