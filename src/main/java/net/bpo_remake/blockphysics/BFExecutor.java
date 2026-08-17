package net.bpo_remake.blockphysics;

import java.util.concurrent.ThreadLocalRandom;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.bpo_remake.BPO_Remake_Config;
import net.bpo_remake.blockphysics.BFTask.Type;
import net.bpo_remake.blockphysics.features.TransformFeature;
import net.bpo_remake.entity.AdvancedFallingBlockEntity;
import net.bpo_remake.util.BFUtils;
import net.bpo_remake.util.blockupdate.BasicExecutor;

public class BFExecutor extends BasicExecutor {

	private final float G = 9.81E-6F;

	private final BlockState state;
	private final BlockPos pos;
	private final Block block;
	private final BFTask task;
	private final BlockPhysicsData param;
	private final FeatureContainer feature;
	private final WWS castOwner;
	private static boolean ssa = false;
	private static int MAX_CEILING_PROOF = BPO_Remake_Config.MAIN.maxCeilingProof;

	private boolean ocuFail = false;

	public BFExecutor(BFTask task) {
		super(task.owner.world, task.owner);
		this.task = task;
		this.pos = BlockPos.of(task.pos);
		this.state = getBlockState(pos);
		this.block = this.state.getBlock();
		this.param = getParam(block, pos, w);
		this.feature = BFUtils.getFeatures(block);
		this.castOwner = (WWS) owner;
	}

	@Override
	protected void applyAction(BlockPos pos, BlockState newState, BlockState oldState, Level world) {
		if (newState == oldState) {
			return;
		}
		LevelChunk chunk = getChunk(pos);
		if (chunk == null) {
			return;
		}
		Block block = newState.getBlock();

		if (world instanceof ServerLevel serverLevel && serverLevel.isPositionEntityTicking(pos)) {
			// Push volatile world updates back to the main server thread to avoid FastUtil iterator crashes
			serverLevel.getServer().execute(() -> {
				world.sendBlockUpdated(pos, oldState, newState, 3);
				world.updateNeighborsAt(pos, block);
				
				if (newState.hasAnalogOutputSignal()) {
					world.updateNeighbourForOutputSignal(pos, block);
				}

				newState.updateNeighbourShapes(world, pos, 0);
				newState.onPlace(world, pos, oldState, false);

				BFManager.addOnAddedTask(serverLevel, pos, newState, oldState, 3, chunk);

				if ((newState.getLightBlock(world, pos) != oldState.getLightBlock(world, pos)
						|| newState.getLightEmission(world, pos) != oldState.getLightEmission(world, pos) || !newState.canOcclude()
						|| !oldState.canOcclude())) {
					world.getChunkSource().getLightEngine().checkBlock(pos);
				}
			});
		}
	}

	public static Direction[] getRandomizedDirections(boolean addVertical) {
		Direction[] dirs = new Direction[addVertical ? 6 : 4];
		if (addVertical) {
			dirs[4] = Direction.DOWN;
			dirs[5] = Direction.UP;
		}
		int i0 = ThreadLocalRandom.current().nextInt(4);
		for (int index = 0; index < 4; ++index) {
			dirs[index] = Direction.from2DDataValue((index + i0) % 4);
		}
		return dirs;
	}


	@Override
	public void run() {
		if (w.isOutsideBuildHeight(pos)) { 
			return;
		}
		LevelChunk chunk = getChunk(pos);
		if (chunk == null) {
			return;
		}
		if (w instanceof ServerLevel serverLevel && !serverLevel.isPositionEntityTicking(pos)) {
			return;
		}

		runS();
	}

	private boolean isValidForReplace(BlockState state) {
		if (state.is(Blocks.MOVING_PISTON)) {
			return false;
		}
		boolean b = state.canBeReplaced();
		BlockPhysicsData bp = getParam(state);
		if (bp != null) {
			b = b || (bp.fragile && bp.strength < 0.001);
		}
		return b;
	}

	private boolean slide(BlockPos pos0) {
		for (Direction d : BFExecutor.getRandomizedDirections(false)) {
			BlockPos pos2 = pos0.relative(d);
			BlockState state2 = getBlockState(pos2);
			if (isValidForReplace(state2)) {
				BlockPos pos3 = pos2.below();
				BlockState state3 = getBlockState(pos3);
				if (isValidForReplace(state3) && occupyPos(pos3)) {

					BlockState oldstate = editor.setState(pos0, Blocks.AIR.defaultBlockState());
					BlockState fallstate = fallConvert(oldstate);
					if (fallstate == null || fallstate.isAir()) {
						return false;
					}

					// Off-thread physics setup
					AdvancedFallingBlockEntity entity = new AdvancedFallingBlockEntity(w, pos0.getX() + 0.5, pos0.getY(), pos0.getZ() + 0.5, fallstate);
					BlockPhysicsData fallParam = getParam(fallstate);
					entity.slideDirection = (byte) d.get2DDataValue();
					entity.pars = fallParam;
					entity.setOnGround(false);

					// Defer BlockEntity reading, NBT extraction, and entity spawning to Main Thread
					if (w instanceof ServerLevel serverLevel) {
						serverLevel.getServer().execute(() -> {
							if (fallstate.hasBlockEntity()) {
								BlockEntity te = w.getBlockEntity(pos0);
								if (te != null) {
									entity.tileEntityData = te.saveWithFullMetadata();
									te.setRemoved();
								}
							}
							addEntity(entity);
						});
					}
					return true;
				}
			}
		}
		if (ocuFail) {
			WWS.pushDelaydedTask(new BFTask(castOwner, pos, task.type), 2);
		}
		return false;
	}

	public boolean runS() {
		if (isAir(state) || !param.falling || block == Blocks.BEDROCK || (block instanceof LiquidBlock)) {
			return false;
		}
		return tryFall();
	}

	private boolean tryFall() {
		BlockPos posd = pos.below();
		BlockState stated = getBlockState(posd);

		if (feature != null && !feature.isEmpty() && feature.contains(FeatureContainer.Type.LEAVES)) {
			if (canFall(stated)) {
				if (!checkLeaves()) {
					fall();
					return true;
				}
			}
			return false;
		}

		if (task.type == Type.DOWNRAY) {
			if (!checkDownray(pos, state, param)) {
				return true;
			}
		} else {
			if (canFall(stated)) {
				if (!checkSnap(pos, state, param)) {
					fall();
					return true;
				}
			} else {
				if (param.slide) {
					if (slide(pos)) {
						return false;
					}
				}
				addDownrayTask(posd);
			}
		}
		return false;
	}

	private boolean checkLeaves() {
		return state.getValue(BlockStateProperties.DISTANCE) < 7;
	}

	private BlockState fallConvert(BlockState state) {
		if (state == null) {
			return null;
		}
		TransformFeature tf = BFUtils.getFeatures(state.getBlock()).get(FeatureContainer.Type.TRANSFORM);
		if (tf != null && tf.onFall()) {
			return tf.fallState;
		}
		return state;
	}

	private void fall(BlockPos pss) {
		boolean fire = false;
		BlockState oldstate = editor.setMaskedBlockState(pss, Blocks.AIR.defaultBlockState());
		BlockState fallstate = fallConvert(oldstate);

		if (fallstate != null && !fallstate.isAir()) {
			for (Direction dir : Direction.values()) {
				if (fallstate.isFlammable(w, pss, dir)) {
					BlockPos pos2 = pss.relative(dir);
					if (getBlockState(pos2).is(BlockTags.FIRE)) {
						fire = true;
						break;
					}
				}
			}
			applyAction(pss, Blocks.AIR.defaultBlockState(), oldstate, w);
		} else {
			return;
		}

		// Off-thread entity construction & physics parameter lookup
		AdvancedFallingBlockEntity entity = new AdvancedFallingBlockEntity(w, pss.getX() + 0.5, pss.getY(), pss.getZ() + 0.5, fallstate);
		BlockPhysicsData fallParam = getParam(fallstate);

		if (fire) {
			entity.setRemainingFireTicks(100);
		}
		entity.pars = fallParam;

		// Push BlockEntity reading, NBT saving, and entity spawning to the Main Server Thread
		if (w instanceof ServerLevel serverLevel) {
			serverLevel.getServer().execute(() -> {
				if (fallstate.hasBlockEntity()) {
					BlockEntity te = w.getBlockEntity(pss);
					if (te != null) {
						entity.tileEntityData = te.saveWithFullMetadata();
						te.setRemoved();
					}
				}
				addEntity(entity);
			});
		}
	}

	private void fall() {
		fall(pos);
	}

	private boolean isHorizontallySupported(BlockPos pos, BlockState state, BlockPhysicsData param) {
		if (param.ceiling && checkCeiling(pos, state, param)) {
			return true;
		}
		if (checkPane(pos, state, param, true)) {
			return true;
		}
		if (param.arc > param.linear && checkArc(pos, state, param)) {
			return true;
		}
		if (param.diagonal && checkDiagonal(pos, state, param)) {
			return true;
		}
		return false;
	}

	private boolean tryHang(BlockPos pos0, BlockState state0, BlockPhysicsData param0, float addedForce) {
		BlockPos currentPos = pos0;
		BlockState currentState = state0;
		BlockPhysicsData currentParam = param0;
		
		float accumulatedForce = (param0.mass * G) + addedForce;
		
		int lim = BPO_Remake_Config.MAIN.downCheckLimit;
		int checks = 0;
		int maxY = w.getMaxBuildHeight();

		while (currentPos.getY() < maxY) {
			if (lim != -1 && checks >= lim) {
				return true; // Performance limit safety
			}
			checks++;

			BlockPos posAbove = currentPos.above();
			BlockState stateAbove = getBlockState(posAbove);
			BlockPhysicsData paramAbove = getParam(stateAbove);

			boolean canHold = canSupport(currentState, stateAbove, currentPos, posAbove, currentParam, paramAbove, accumulatedForce, false);
			if (!canHold) {
				return false; // Joint snaps under weight!
			}

			if (!paramAbove.falling && !paramAbove.fragile) {
				return true;
			}

			// 3. Is the block above anchored horizontally (e.g. part of an arch, roof, or beam)?
			if (isHorizontallySupported(posAbove, stateAbove, paramAbove)) {
				return true; // Found a stable roof/arch anchor!
			}

			// 4. Move up the chain and accumulate mass for the next block up
			accumulatedForce += (paramAbove.mass * G);
			
			currentPos = posAbove;
			currentState = stateAbove;
			currentParam = paramAbove;
		}

		return false;
	}

	private boolean checkSnap(BlockPos pos0, BlockState state0, BlockPhysicsData param0) {

		boolean usp = false;
		if (task.type != Type.DOWNRAY) {
			BlockPos posu = pos0.above();
			BlockState stateu = getBlockState(posu);
			usp = canSupport(state0, stateu, pos0, posu, param0, getParam(stateu), param0.mass * G);
		} else {
			usp = true;
		}
		if (param0.hanging && usp && tryHang(pos0, state0, param0, 0f)) {
			return true;
		}

		boolean bl = false;
		if (param0.ceiling) {
			bl = bl || checkCeiling(pos0, state0, param0);
		}

		bl = bl || checkPane(pos0, state0, param0, usp);

		if (!bl && param0.arc > param0.linear) {
			bl = bl || checkArc(pos0, state0, param0);
		}

		if (!bl && param0.diagonal) {
			return checkDiagonal(pos0, state0, param0);
		}

		return bl;
	}

	private boolean checkDiagonal(BlockPos pos0, BlockState state0, BlockPhysicsData param0) {
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			BlockPos pos1 = pos0.relative(dir);
			BlockPos pos1d = pos1.below();
			BlockState state1d = getBlockState(pos1d);
			BlockPhysicsData par1d = getParam(state1d);
			if (canSupport(state0, state1d, pos0, pos1, param0, par1d, param0.mass * G)) {
				addDownrayTask(pos1d);
				return true;
			}
			BlockPos pos2 = pos1.relative(dir.getClockWise());
			BlockPos pos2d = pos2.below();
			BlockState state2d = getBlockState(pos2d);
			BlockPhysicsData par2d = getParam(state2d);
			if (canSupport(state0, state2d, pos0, pos1, param0, par2d, param0.mass * G)) {
				addDownrayTask(pos2);
				return true;
			}
		}
		return false;
	}

	private boolean checkUpray(BlockPos pos0, BlockState state0, BlockPhysicsData param0) {
		return checkRay(pos0, state0, param0, true);
	}

	private boolean checkDownray(BlockPos pos0, BlockState state0, BlockPhysicsData param0) {
		/* 
		BlockPos posBelow = pos0.below();

		// Buoyancy check: Blocks with mass < 1000 float on static water
		if (param0 != null && param0.mass < 1000.0f) {
			// Use 'w' or 'level' (whichever field holds Level in BFExecutor)
			FluidState fluidBelow = this.w.getFluidState(posBelow); 
			if (!fluidBelow.isEmpty() && fluidBelow.isSource() && fluidBelow.is(FluidTags.WATER)) {
				return true; // Supported by static water buoyancy!
			}
		}
			*/
		return checkRay(pos0, state0, param0, false);
	}

	private boolean checkRay(BlockPos pos0, BlockState state0, BlockPhysicsData param0, boolean up) {
		BlockPos pos2 = pos0;
		BlockState state2 = state0;
		BlockState state1;
		BlockPos pos1;
		BlockPhysicsData par1;
		BlockPhysicsData par2 = param0;
		float force = param0.mass * G;
		boolean sucess = false;
		boolean ds = false;
		int lim = BPO_Remake_Config.MAIN.downCheckLimit;
		
		int minY = w.getMinBuildHeight();
		int maxY = w.getMaxBuildHeight();

		while (pos2.getY() < maxY && pos2.getY() >= minY && !sucess) { 
			if (!up) {
				if (lim != -1 && lim <= task.counter) {
					return true;
				}
				task.counter++;
			}
			par1 = par2;
			pos1 = pos2;
			state1 = state2;
			pos2 = up ? pos2.above() : pos2.below();
			state2 = getBlockState(pos2);
			par2 = getParam(state2);
			force += (par2.mass * G);

			if ((!par2.fragile && !par2.falling) || (!par1.fragile && !par1.falling)) {
				return true;
			}

			ds = canSupport(state1, state2, pos1, pos2, par1, par2, force, false);

			if (!ds && !checkSnap(pos1, state1, par1)) {
				if (!up) {
					fall(pos1);
				}
				return false;
			} else if (!ds) {
				return true;
			}
		}
		return sucess;
	}

	private boolean checkArc(BlockPos pos0, BlockState state0, BlockPhysicsData par0) {
		int[] holdDist = new int[4];

		for (Direction dir : Direction.Plane.HORIZONTAL) {
			int d = 0;
			float force = par0.mass * G;
			boolean success = false;
			BlockPos pos1 = pos0;
			BlockState state1 = state0;
			BlockPhysicsData par1 = par0;
			w1: while (d++ <= par0.arc && !success) {
				BlockPos pos2 = pos1.relative(dir);
				BlockState state2 = getBlockState(pos2);
				BlockPhysicsData par2 = getParam(state2);
				force += par2.mass * G;
				if (canSupport(state1, state2, pos1, pos2, par1, par2, force, true)) {
					if (supportDown(pos2, state2, par2, force)) {
						holdDist[dir.getOpposite().get2DDataValue()] = d;
						break w1;
					}
					if (par2.arc < d) {
						break w1;
					}
					pos1 = pos2;
					state1 = state2;
					par1 = par2;
				} else {
					break w1;
				}
			}
		}

		for (Direction dir : Direction.Plane.HORIZONTAL) {
			int hd = holdDist[dir.get2DDataValue()];
			if (hd == 0) continue;
			
			int d = hd - 2;
			float force = par0.mass * G;
			boolean success = false;
			boolean upped = false;
			BlockPos pos1 = pos0;
			BlockState state1 = state0;
			BlockPhysicsData par1 = par0;
			
			w1: while (d++ <= par0.arc && !success) {
				BlockPos pos2 = pos1.relative(dir);
				BlockState state2 = getBlockState(pos2);
				BlockPhysicsData par2 = getParam(state2);
				force += par2.mass * G;
				boolean el = true;
				
				if (canSupport(state1, state2, pos1, pos2, par1, par2, force, true)) {
					if (supportDown(pos2, state2, par2, force)) {
						return true;
					}
					if (par2.arc >= d) {
						upped = false;
						pos1 = pos2;
						state1 = state2;
						par1 = par2;
						el = false;
					}
				}
				if (el) {
					if (upped) break w1;
					
					pos2 = pos1.above();
					state2 = getBlockState(pos2);
					par2 = getParam(state2);
					
					if (par2.arc > 0 && par2.arc < d) break w1;
					
					upped = true;
					if (canSupport(state1, state2, pos1, pos2, par1, par2, force, true)) {
						d = hd - 3;
						pos1 = pos2;
						state1 = state2;
						par1 = par2;
					} else {
						break w1;
					}
				}
			}
		}
		return false;
	}

	private boolean checkCeiling(BlockPos pos1, BlockState state1, BlockPhysicsData par1) {
		boolean mode = true;
		Direction dir = Direction.EAST;

		BlockPos pos2 = pos1.relative(dir);
		BlockState state2 = getBlockState(pos2);
		BlockPhysicsData par2 = getParam(state2);
		float force = par1.mass * G;
		if (canSupport(state1, state2, pos1, pos2, par1, par2, force, mode)) {
			BlockPos pos3 = pos1.relative(dir.getOpposite());
			BlockState state3 = getBlockState(pos3);
			BlockPhysicsData par3 = getParam(state3);
			if (canSupport(state1, state3, pos1, pos3, par1, par3, force, mode)) {
				if (proofCeli(pos2, state2, par2, dir, mode, force)
						&& proofCeli(pos3, state3, par3, dir.getOpposite(), mode, force)) {
					return true;
				}
			}
		}
		
		dir = Direction.NORTH;
		pos2 = pos1.relative(dir);
		state2 = getBlockState(pos2);
		par2 = getParam(state2);
		if (canSupport(state1, state2, pos1, pos2, par1, par2, force, mode)) {
			BlockPos pos3 = pos1.relative(dir.getOpposite());
			BlockState state3 = getBlockState(pos3);
			BlockPhysicsData par3 = getParam(state3);
			if (canSupport(state1, state3, pos1, pos3, par1, par3, force, mode)) {
				if (proofCeli(pos2, state2, par2, dir, mode, force)
						&& proofCeli(pos3, state3, par3, dir.getOpposite(), mode, force)) {
					return true;
				}
			}
		}
		return false;
	}

	private boolean proofCeli(BlockPos pos0, BlockState state0, BlockPhysicsData param0, Direction dir, boolean mode, float force) {
		int maxDist = MAX_CEILING_PROOF;
		int dist = 0;
		BlockPos pos1 = pos0;
		BlockState state1 = state0;
		BlockPhysicsData par1 = param0;

		while (dist++ <= maxDist) {
			force += (par1.mass * G);
			BlockPos pos2 = pos1.relative(dir);
			BlockState state2 = getBlockState(pos2);
			BlockPhysicsData par2 = getParam(state2);
			if (canSupport(state1, state2, pos1, pos2, par1, par2, force, mode)) {
				if (supportDown(pos2, state2, par2, force)) {
					return true;
				}
				pos1 = pos2;
				state1 = state2;
				par1 = par2;
			} else {
				return false;
			}
		}
		return false;
	}

	private boolean checkPane(BlockPos pos, BlockState state, BlockPhysicsData param, boolean usp) {
		int dist = Math.max(param.linear, param.radial);
		if (dist < 1) {
			return false;
		}

		// Fastutil set to avoid Object overhead. Pre-allocate size if possible for speed.
		LongSet posset = new LongOpenHashSet(16); 
		
		// HUGE Thread-safety fix: Use ThreadLocalRandom instead of w.getRandom()
		for (Direction dir : getRandomizedDirections(false)) {
			int i = 0;
			float force = param.mass * G; // Assuming G is your gravity constant
			BlockPos pos1 = pos;
			BlockState state1 = state;
			BlockPhysicsData par1 = param;
			posset.add(pos.asLong());
			
			while (i < dist) {
				++i;
				BlockPos pos2 = pos.relative(dir, i);
				BlockState state2 = getBlockState(pos2);
				BlockPhysicsData par2 = getParam(state2);
				posset.add(pos2.asLong());

				if (canSupport(state1, state2, pos1, pos2, par1, par2, force)) {
					if (ssa) {
						addDownrayTask(pos2.below());
						return true;
					}
					if (supportDown(pos2, state2, par2, force)) {
						return true;
					} else {
						int remainDist = param.radial - i;
						if (remainDist > 0) {
							if (radialize(pos2, state2, par2, dir.getClockWise(), force, posset, remainDist)
									|| radialize(pos2, state2, par2, dir.getCounterClockWise(), force, posset, remainDist)) {
								return true;
							}
						}
					}
				} else {
					break;
				}
				force += (par2.mass * G);
				pos1 = pos2;
				state1 = state2;
				par1 = par2;
			}
		}
		return false;
	}

	private boolean radialize(BlockPos pos0, BlockState state0, BlockPhysicsData par0, Direction dir0, float force0,
			LongSet set, int dist0) {

		BlockPos pos1 = pos0.relative(dir0);
		if (!set.add(pos1.asLong())) {
			return false;
		}

		// ArrayDeque is very fast, but pre-sizing it prevents array resizing overhead
		java.util.Queue<Quad> queue = new java.util.ArrayDeque<>(16);
		queue.add(new Quad(pos1, getBlockState(pos1), getParam(getBlockState(pos1)), dist0));

		while (!queue.isEmpty()) {
			Quad q = queue.poll();
			
			// Thread-safety fix here as well
			for (Direction dir : getRandomizedDirections(false)) {
				float currentForce = force0 + (q.par.mass * G);
				if (supportDown(q.pos, q.state, q.par, currentForce)) {
					return true;
				}
				if (q.dist < 1) break;
				
				BlockPos pos2 = q.pos.relative(dir);
				if (set.contains(pos2.asLong()) || onLine(pos2)) {
					continue;
				}
				
				BlockState state2 = getBlockState(pos2);
				BlockPhysicsData par2 = getParam(state2);
				
				if (canSupport(q.state, state2, q.pos, pos2, q.par, par2, currentForce)) {
					set.add(pos2.asLong()); // Mark visited immediately to prevent duplicates
					queue.add(new Quad(pos2, state2, par2, q.dist - 1));
				}
			}
		}
		return false;
	}

	private boolean onLine(BlockPos pos2) {
		return pos.getX() == pos2.getX() || pos.getZ() == pos2.getZ();
	}

	private boolean supportDown(BlockPos pos0, BlockState state0, BlockPhysicsData par0, float force) {
		BlockPos posd = pos0.below();
		BlockState stated = getBlockState(posd);
		BlockPhysicsData pard = getParam(stated);
		
		if (canSupport(state0, stated, pos0, posd, par0, pard, force)) {
			addDownrayTask(posd);
			return true;
		}
		if (par0.diagonal && checkDiagonal(pos0, state0, par0)) {
			return true;
		}
		return false;
	}

	private boolean canFall(BlockState stated) {
		float force = param.mass * G;
		BlockPos posd = pos.below();
		boolean support = canSupport(state, stated, pos, posd, param, getParam(stated), force);
		return !support;
	}

	private boolean checkLogs(BlockState state1, BlockState state2, Direction dir) {
		FeatureContainer fc1 = BFUtils.getFeatures(state1.getBlock());
		FeatureContainer fc2 = BFUtils.getFeatures(state2.getBlock());

		boolean c = false;
		boolean bl = false;
		if (fc1 != null && !fc1.isEmpty()) {
			if (fc1.contains(FeatureContainer.Type.LOGS)) {
				c = true;
				bl = !state1.getValue(BlockStateProperties.AXIS).equals(dir.getAxis());
			}
		}

		if (bl) return true;
		
		if (c && fc2 != null && !fc2.isEmpty()) {
			if (fc2.contains(FeatureContainer.Type.LOGS) && !state2.getValue(BlockStateProperties.AXIS).equals(dir.getAxis())) {
				return true;
			}
		}

		return false;
	}

	private boolean canSupport(BlockState state1, BlockState state2, BlockPos pos1, BlockPos pos2,
			BlockPhysicsData par1, BlockPhysicsData par2, float force, boolean... flags) {
		ssa = false;
		if (isAir(state2) || state2.getBlock() instanceof LiquidBlock) {
			return false;
		}
		Direction dir = dirFromVec(pos1, pos2);
		if (!param.diagonal && dir != Direction.DOWN && checkLogs(state1, state2, dir)) {
			return false;
		}
		boolean arc = flags.length > 0 && flags[0];

		net.minecraft.world.phys.shapes.VoxelShape voxelShape2 = state2.getCollisionShape(w, pos2);
		if (voxelShape2.isEmpty()) {
			return false;
		}

		if (par2.strength < force) {
			return false;
		}

		if (!par2.falling && !par2.fragile) {
			return true;
		}

		boolean empty = par1.attachIgnore.isEmpty();
		boolean empty2 = par2.attachIgnore.isEmpty();
		boolean ssa2 = false;

		if (dir != Direction.DOWN && !arc && !par1.selfList.contains(state2.getBlock())) {
			if (par1.attach) {
				if (!empty && par1.attachIgnore.contains(state2.getBlock())) {
					return false;
				}
			} else {
				if (!empty && par1.attachIgnore.contains(state2.getBlock())) {
					ssa2 = true;
				} else {
					return false;
				}
			}
			if (!par2.attach) {
				if (!(!empty2 && par2.attachIgnore.contains(state1.getBlock()))) {
					if (ssa2) {
						ssa = true;
						return true;
					}
					return false;
				}
			}
		}
		return true;
	}

	public static BlockPhysicsData getParam(Block b, BlockPos pos, Level w) {
		return BFUtils.getParam(b, pos, w);
	}

	private BlockPhysicsData getParam(BlockState s) {
		return getParam(s.getBlock(), pos, w);
	}

	private void addDownrayTask(BlockPos p) {
		int lim = BPO_Remake_Config.MAIN.downCheckLimit;
		if (lim != -1 && lim <= task.counter) {
			return;
		}
		if (p.getY() >= pos.getY()) {
			p = new BlockPos(p.getX(), pos.getY() - 1, p.getZ());
		}
		BFTask newTask = new BFTask(castOwner, p, Type.DOWNRAY);
		newTask.counter = task.counter + 1;
		WWS.pushTask(newTask);
	}

	private static class Quad {
		public final BlockPos pos;
		public final BlockState state;
		public final BlockPhysicsData par;
		public final int dist;

		public Quad(BlockPos pos, BlockState state, BlockPhysicsData par, int dist) {
			this.pos = pos;
			this.state = state;
			this.par = par;
			this.dist = dist;
		}
	}

	private boolean occupyPos(BlockPos pos) {
		if (BFUtils.occupyPos(castOwner, pos)) {
			return true;
		}
		ocuFail = true;
		return false;
	}
}