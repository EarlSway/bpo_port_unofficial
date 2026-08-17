package net.bpo_remake.blockphysics;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.server.level.ServerLevel;
import net.bpo_remake.BPO_Remake_Config;
import net.bpo_remake.blockphysics.BFTask.Type;
import net.bpo_remake.entity.AdvancedFallingBlockEntity;
import net.bpo_remake.util.BFUtils;
import net.bpo_remake.util.blockupdate.BlockUpdataer;
import net.bpo_remake.util.data.ChunkData;
import net.bpo_remake.api.ILevelExtended;
import net.bpo_remake.util.data.ChunkSectionAdditionalData;

public class BFManager {

	public static void addTask(ServerLevel w, BlockPos pos, BlockState state, BFTask.Type type) {
		Block block = state.getBlock();

		// 1.20 Fix: Replace Material checks with direct BlockState/FluidState queries
		if (state.isAir() || !state.getFluidState().isEmpty() || block == Blocks.BEDROCK || block instanceof LiquidBlock) {
			return;
		}

		WWS wws = ((ILevelExtended) w).getWWS().getTyped(WWS.class);
		if (wws.inBlacklist) {
			return;
		}

		BFTask task = new BFTask(wws, pos, type);
		BlockPhysicsData param = BFUtils.getParam(block, pos, w);

		int time = switch (type) {
			case UPDATE, NEIGHBOR_UP -> 1;
			case NEIGHBOR -> param.slide ? 2 : 0;
			case PLACED -> 0;
			default -> 0;
		};

		WWS.pushDelaydedTask(task, time);
	}

	public static void addRandomTask(ServerLevel w, BlockPos pos, BlockState state) {
		// addTask(w, pos, state, Type.RANDOM);
	}

	public static void addUpdateTask(ServerLevel w, BlockPos pos, BlockState state) {
		addTask(w, pos, state, Type.UPDATE);
	}

	public static void addOnAddedTask(ServerLevel w, BlockPos pos, BlockState state, BlockState oldState, int flags, LevelChunk chunk) {

		boolean flag16 = (flags & 16) != 0;

		ChunkData data = ChunkSectionAdditionalData.getTyped(chunk, pos.getY() >> 4, ChunkData.class);
		if (data != null) {
			data.setNatural(pos.getX(), pos.getY(), pos.getZ(), flag16);
		}

		if (flag16) {
			return;
		}

		Block b = state.getBlock();
		Block bo = oldState.getBlock();
		
		if (b instanceof LiquidBlock || bo instanceof LiquidBlock) {
			return;
		}

		// Fix 1: Material check -> isAir()
		if (!state.isAir()) {
			addTask(w, pos, state, Type.PLACED);
		} else if (BFUtils.getParam(oldState.getBlock(), pos, w).canBeDiagonal()) {

			for (Direction dir : Direction.Plane.HORIZONTAL) {
				// Fix 2 & 3: offset -> relative, up -> above
				BlockPos pos1 = pos.relative(dir);
				BlockPos pos1u = pos1.above();
				BlockState state1u = w.getBlockState(pos1u);
				addTask(w, pos1u, state1u, Type.NEIGHBOR);

				// Fix 4: rotateY -> getClockWise
				BlockPos pos2 = pos1u.relative(dir.getClockWise());
				BlockState state2 = w.getBlockState(pos2);
				addTask(w, pos2, state2, Type.NEIGHBOR);

				BlockPos pos3 = pos1.relative(dir.getClockWise());
				BlockState state3 = w.getBlockState(pos3);
				addTask(w, pos3, state3, Type.NEIGHBOR);
			}
		}
		for (Direction dir : Direction.values()) {
			BlockPos pos2 = pos.relative(dir);
			addNeighborTask(w, pos2, pos, w.getBlockState(pos2), b);
		}
	}

	public static void addNeighborTask(ServerLevel w, BlockPos pos, BlockPos fromPos, BlockState state, Block block) {

		// Fix 1, 2, 3: isAir, above, below
		if (!state.isAir()) {
			addTask(w, pos.above(), w.getBlockState(pos.above()), Type.NEIGHBOR_UP);
			boolean b = pos.below().equals(fromPos);
			addTask(w, pos, state, b ? Type.NEIGHBOR_UP : Type.NEIGHBOR);
		}
	}

	public static void stepOnBlock(Level worldIn, BlockPos pos, Entity entityIn, BlockState state) {
		if (!worldIn.isClientSide && entityIn.getType() == EntityType.PLAYER && BPO_Remake_Config.MAIN.triggerOnStep) {
			addTask((ServerLevel) worldIn, pos, state, Type.UPDATE);
		}
	}

	public static boolean onExplosion(Explosion expl, Level w) {

		Vec3 ep = expl.getPosition();
		for (BlockPos pos : expl.getToBlow()) {
			Vec3 motion = new Vec3(pos.getX() - ep.x + 0.5, pos.getY() - ep.y + 0.1, pos.getZ() - ep.z + 0.5);
			Vec3 norm = motion.normalize();
			motion = norm.scale(1D / motion.lengthSqr());
			fall(pos, w, motion);
		}
		return false;
	}

	@SuppressWarnings("deprecation")
	private static void fall(BlockPos pos, Level w, Vec3 motion) {
		// Fast off-thread check
		BlockState fallstate = w.getBlockState(pos);
		if (fallstate.isAir()) return;

		// Off-thread parameter fetch (Safe)
		BlockPhysicsData fallParam = BFExecutor.getParam(fallstate.getBlock(), pos, w);

		// Defer BlockEntity reads, NBT saving, setBlock, and entity spawning to Main Thread
		Runnable mainThreadTask = () -> {
			BlockState current = w.getBlockState(pos);
			if (current.isAir()) return;

			// Safe Main Thread Block Entity NBT saving
			CompoundTag tileData = null;
			if (current.hasBlockEntity()) {
				BlockEntity te = w.getBlockEntity(pos);
				if (te != null) {
					tileData = te.saveWithFullMetadata();
					te.setRemoved();
				}
			}

			w.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);

			AdvancedFallingBlockEntity entity = new AdvancedFallingBlockEntity(
				w, 
				pos.getX() + 0.5, 
				pos.getY(), 
				pos.getZ() + 0.5, 
				current
			);

			entity.tileEntityData = tileData;
			entity.setDeltaMovement(motion);
			entity.pars = fallParam;
			entity.fallTime = -3;
			
			BlockUpdataer.addEntity(entity);
			
			if (entity.wws != null && entity.wws.collisionMap != null) {
				entity.wws.collisionMap.addBox(entity, entity.getBoundingBox());
			}
		};

		if (!w.isClientSide() && w.getServer() != null && !w.getServer().isSameThread()) {
			w.getServer().execute(mainThreadTask);
		} else {
			mainThreadTask.run();
		}
	}
}