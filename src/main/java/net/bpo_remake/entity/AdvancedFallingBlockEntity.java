package net.bpo_remake.entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Stream;


import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.sounds.SoundEvent;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;
import net.minecraft.CrashReportCategory;

import net.bpo_remake.BPO_Remake;
import net.bpo_remake.BPO_Remake_Config;
import net.bpo_remake.blockphysics.BFExecutor;
import net.bpo_remake.blockphysics.BlockPhysicsData;
import net.bpo_remake.blockphysics.FeatureContainer;
import net.bpo_remake.blockphysics.WWS;
import net.bpo_remake.blockphysics.features.TransformFeature;
import net.bpo_remake.registry.Entities;
import net.bpo_remake.util.BFUtils;
import net.bpo_remake.api.ILevelExtended;
import net.bpo_remake.util.other.Pair;

import java.util.List;
import java.util.Queue;

public class AdvancedFallingBlockEntity extends Entity implements IEntityAdditionalSpawnData {

	public final WWS wws;

	private final float G = 9.81E0F;
	private final float TG = G / 400;
	private final float BDZ = 1 * TG + 0.005F;


	private static final int ABSOLUTE_MAX_RADIUS = 24;
	private static final int[][][] SHELL_OFFSETS = buildShellOffsets(ABSOLUTE_MAX_RADIUS);

	private int getMaxShellRadius() {
        return BPO_Remake_Config.MAIN.maxCrammedSearchRadius;
	}
	
	private DisplacementContext displacementContext;

	public void setDisplacementContext(DisplacementContext context) {
		this.displacementContext = context;
	}

	public DisplacementContext getDisplacementContext() {
		return this.displacementContext;
	}

	@OnlyIn(Dist.CLIENT)
	public BlockEntity te;
	@OnlyIn(Dist.CLIENT)
	public byte slideDirectionV;

	public BlockPhysicsData pars;
	public TransformFeature conv;

	public byte slideProgress = -1;
	public byte slideDirection = -1;

	public boolean fall = false;
	public boolean slided = false;
	private boolean isDisplacing = false;

	private boolean crm = false;
	private int crmTm = 0;

	private BlockState fallTile = Blocks.SAND.defaultBlockState();
	public int fallTime;
	public CompoundTag tileEntityData = null;
	public BlockPos slidePos = BlockPos.ZERO;

	protected static final EntityDataAccessor<Byte> SLIDE_PROGRESS = SynchedEntityData
			.defineId(AdvancedFallingBlockEntity.class, EntityDataSerializers.BYTE);
	protected static final EntityDataAccessor<Byte> SLIDE_DIRECTION = SynchedEntityData
			.defineId(AdvancedFallingBlockEntity.class, EntityDataSerializers.BYTE);
	protected static final EntityDataAccessor<BlockPos> SLIDE_POS = SynchedEntityData
			.defineId(AdvancedFallingBlockEntity.class, EntityDataSerializers.BLOCK_POS);

	public AdvancedFallingBlockEntity(EntityType<? extends Entity> t, Level w) {
		super(t, w);
		this.wws = ((ILevelExtended) w).getWWS().getTyped(WWS.class);
		refteshPars();
	}

	public static EntityType<? extends Entity> getForReg(String id) {
		return EntityType.Builder
				.of(AdvancedFallingBlockEntity::new, MobCategory.MISC)
				.sized(0.98F, 0.98F) // Slightly smaller than 1.0F prevents collision-stuck loops
				.clientTrackingRange(6)
				.updateInterval(2)
				.setShouldReceiveVelocityUpdates(true)
				.build(id);
	}

	public AdvancedFallingBlockEntity(Level worldIn, double x, double y, double z, BlockState fallingBlockState) {
		super(Entities.ADVANCED_FALLING_BLOCK.get(), worldIn);
		this.wws = (WWS) ((ILevelExtended) worldIn).getWWS().getTyped(WWS.class);
		if (fallingBlockState != null && !fallingBlockState.isAir()) {
			this.fallTile = fallingBlockState;
		}
		refteshPars();
		this.blocksBuilding = true;
		this.setPos(x, y + (double) ((1.0F - this.getBbHeight()) / 2.0F), z);
		this.setDeltaMovement(Vec3.ZERO);
		this.xo = x;
		this.yo = y;
		this.zo = z;
		this.setOnGround(false);
	}

	private void startSlide() {
		if (slideDirection != -1 && slideProgress == -1) {
			entityData.set(SLIDE_DIRECTION, (byte) -1);
			slidePos = blockPosition();
			slideDirectionV = slideDirection;
			slideProgress = 0;
		}
	}

	public void syncData() {
		if (level().isClientSide) {
			slideDirection = entityData.get(SLIDE_DIRECTION);
			startSlide();
		} else {
			entityData.set(SLIDE_DIRECTION, slideDirection);
			if (slideDirection != -1)
				entityData.set(SLIDE_POS, slidePos);
		}
	}

	@Override
	public boolean isAttackable() {
		return false;
	}

	@Override
	public boolean isPickable() {
		return true;
	}

	@Override
	protected void defineSynchedData() {
		this.entityData.define(SLIDE_POS, BlockPos.ZERO);
		this.entityData.define(SLIDE_PROGRESS, (byte) -1);
		this.entityData.define(SLIDE_DIRECTION, (byte) -1);
	}

	@Override
	public boolean canBeCollidedWith() {
		return !this.isRemoved();
	}

	public void tick2() {
		tickMain();
	}

	@Override
	public void tick() {
		if (level().isClientSide) {
			tickMain();
		} else {
			if (wws != null && wws.collisionMap != null) {
				wws.collisionMap.addBox(this, getBoundingBox().expandTowards(getDeltaMovement()));
			}
			WWS.pushAFBT(this);
		}
	}

	public void safeDiscard() {
		if (!level().isClientSide() && level().getServer() != null && !level().getServer().isSameThread()) {
			level().getServer().execute(super::discard);
			return;
		}
		super.discard();
	}

	public void tickMain() {
		syncData();

		// 1. Crammed / Squeezed handling
		if (handleCrammed()) return;

		++fallTime;

		Vec3 velocity = getDeltaMovement();
		if (!Double.isFinite(velocity.x) || !Double.isFinite(velocity.y) || !Double.isFinite(velocity.z)) {
			velocity = Vec3.ZERO;
			setDeltaMovement(velocity);
		}

		if (!this.level().isClientSide) {
			moveCustom();
			BlockPos currentPos = this.blockPosition();

			// 2. Water Buoyancy Check (Instant skip if mass >= 1000)
			//if (checkWaterBuoyancy(currentPos, velocity)) {
				//return;
			//}

			// Make effectively final variable for lambda usage
			final Vec3 finalVel = velocity;

			// Entity collision & damage
			AABB box = getBoundingBox();
			if (wws != null && wws.collisionMap != null && Double.isFinite(box.minX) && Double.isFinite(box.minY) && Double.isFinite(box.minZ)) {
				for (Pair<Entity, AABB> pair : wws.collisionMap.getEntities(box)) {
					Entity target = pair.a;
					if (target != null && target.isAlive()) {
						if (level().getServer() != null && !level().getServer().isSameThread()) {
							level().getServer().execute(() -> damageEntity(finalVel, target));
						} else {
							damageEntity(finalVel, target);
						}
					}
				}
			}

			// Slide handling
			if (fall) {
				if (!slided) {
					double vel = velocity.y;
					boolean parsSlide = pars != null && pars.slide;
					float slideChance = pars != null ? pars.slideChance : 0.1f;
					
					boolean willSlide = parsSlide || (vel < -4 * TG && velocity.y < 2 * TG && ThreadLocalRandom.current().nextFloat() < slideChance);
					if (willSlide && slide()) {
						setOnGround(false);
						fall = false;
						return;
					}
				}
				fall = false;
			}

			// Despawn / Landing checks
			if (!this.onGround()) {
				if (this.fallTime > 100 && (currentPos.getY() < level().getMinBuildHeight() || currentPos.getY() > level().getMaxBuildHeight()) || this.fallTime > 600) {
					this.safeDiscard();
				}
			} else if (velocity.lengthSqr() < 0.0001D) {
				onLand();
			}
		} else {
			// Client side sliding animation
			if (slideProgress != -1) {
				slideProgress++;
				if (slideProgress >= BPO_Remake_Config.SLIDESTEPS) {
					slideProgress = -1;
				}
			}
			moveCustom();
		}

		// Fire trail & mid-air ignition effects
		handleFireTrail();
	}


	private boolean handleCrammed() {
		if (crm) {
			crmTm++;
			if (crmTm > 60) {
				if (!tryDisplaceOrLand()) {
					killBreak();
				}
				return true;
			}
		} else {
			crmTm = 0;
		}
		return false;
	}

	private boolean checkWaterBuoyancy(BlockPos pos, Vec3 velocity) {
		// Fast float check: instantly ignores 95% of blocks (stone, dirt, gravel)
		if (this.pars == null || this.pars.mass >= 1000.0f || velocity.y > 0) {
			return false;
		}

		FluidState currentFluid = level().getFluidState(pos);
		FluidState fluidBelow = level().getFluidState(pos.below());

		boolean hitsWaterBelow = fluidBelow.is(net.minecraft.tags.FluidTags.WATER) && fluidBelow.isSource();
		boolean insideWater = currentFluid.is(net.minecraft.tags.FluidTags.WATER) && currentFluid.isSource();

		if (hitsWaterBelow || insideWater) {
			this.setOnGround(true);
			this.setDeltaMovement(Vec3.ZERO);
			onLand();
			return true;
		}
		return false;
	}

	private void handleFireTrail() {
		if (!isOnFire()) return;

		if (this.level().isClientSide) {
			// Use ThreadLocalRandom for thread-safe off-thread random checks
			if (java.util.concurrent.ThreadLocalRandom.current().nextFloat() < 0.4f) {
				double px = this.getRandomX(0.5D);
				double py = this.getRandomY();
				double pz = this.getRandomZ(0.5D);

				Runnable particleTask = () -> this.level().addParticle(
					net.minecraft.core.particles.ParticleTypes.FLAME,
					px, py, pz,
					0.0D, 0.05D, 0.0D
				);

				if (!net.minecraft.client.Minecraft.getInstance().isSameThread()) {
					net.minecraft.client.Minecraft.getInstance().execute(particleTask);
				} else {
					particleTask.run();
				}
			}
		} else if (this.tickCount % 4 == 0) {
			BlockPos midAirPos = blockPosition();
			for (Direction dir : Direction.values()) {
				BlockPos adj = midAirPos.relative(dir);
				
				// Read operations are safe off-thread
				BlockState adjState = level().getBlockState(adj);
				
				if (adjState.isAir() && level().getBlockState(adj.below()).isSolidRender(level(), adj.below())) {
					if (java.util.concurrent.ThreadLocalRandom.current().nextFloat() < 0.2f) {
						// Offload state change to Main Server Thread
						if (level().getServer() != null) {
							level().getServer().execute(() -> {
								if (!this.isRemoved() && level().getBlockState(adj).isAir()) {
									level().setBlock(adj, Blocks.FIRE.defaultBlockState(), 3);
								}
							});
						}
					}
				}
			}
		}
	}

	private void damageEntity(Vec3 vel, Entity e) {
		if (e == null || e == this) return;
		
		float mass = pars != null ? pars.mass : 1000f;
		double damage = vel.lengthSqr() * mass * 0.02 * BPO_Remake_Config.MAIN.damageMultiplier;
		if (damage > 0.75) {
			e.hurt(this.level().damageSources().fallingBlock(this), (float) damage);
		}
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

	public void onLand() {
		if (level().isClientSide) return;

		// Redirect worker threads (SKDS-Worker) to main server thread to prevent crash
		if (level().getServer() != null && !level().getServer().isSameThread()) {
			level().getServer().execute(this::onLand);
			return;
		}

		BlockPos blockpos1 = this.blockPosition();
		BlockState blockstate = this.level().getBlockState(blockpos1);
		if (!blockstate.is(Blocks.MOVING_PISTON)) {
			if (isValidForReplace(blockstate)) {
				set();
			} else {
				// Instead of pushing entities up to the surface (pushOut), displace locally into crater air
				if (!tryDisplaceOrLand()) {
					killBreak(); // Shatter cleanly if no local space is available
				}
			}
		}
	}

	private boolean slide() {
		for (Direction d : BFExecutor.getRandomizedDirections(false)) {
			BlockPos pos0 = blockPosition();
			BlockPos pos2 = pos0.relative(d);
			BlockState state2 = level().getBlockState(pos2);
			if (isValidForReplace(state2)) {
				BlockPos pos3 = pos2.below();
				BlockState state3 = level().getBlockState(pos3);
				if (isValidForReplace(state3) && occupyPos(pos3)) {
					slideDirection = (byte) d.get2DDataValue();
					if (!level().isClientSide)
						slidePos = blockPosition();
					syncData();
					return true;
				}
			}
		}
		return false;
	}

	private boolean occupyPos(BlockPos pos) {
		return BFUtils.occupyPos(wws, pos);
	}

	@Override
	public void remove(RemovalReason reason) {
		WWS.E_COUNT--;
		super.remove(reason);
	}

	public void killBreak() {
		if (this.isRemoved()) return;

		if (!level().isClientSide() && level().getServer() != null && !level().getServer().isSameThread()) {
			level().getServer().execute(this::killBreak);
			return;
		}

		BlockPos pos = blockPosition();
		level().levelEvent(2001, pos, Block.getId(fallTile));
		
		if (isOnFire()) {
			BlockState oldState = level().getBlockState(pos);
			if (isValidForReplace(oldState)) {
				BlockState firestate = Blocks.FIRE.defaultBlockState().updateShape(Direction.UP, oldState,
						level(), pos, pos);
				level().setBlock(pos, firestate, 2);
			}
		}
		
		this.safeDiscard();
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

	private boolean tryDisplaceOrLand() {
		if (this.isRemoved() || level().isClientSide) {
			return false;
		}

		// If already queued for displacement, treat as handled
		if (this.isDisplacing) {
			return true;
		}

		// Lock immediately on worker threads to prevent duplicate scheduling
		if (level().getServer() != null && !level().getServer().isSameThread()) {
			this.isDisplacing = true;
			level().getServer().execute(() -> {
				if (!this.isRemoved()) {
					this.executeDisplacement();
				}
			});
			return true;
		}

		return executeDisplacement();
	}

	private boolean executeDisplacement() {
		if (this.isRemoved()) return false;

		if (!level().isClientSide() && level().getServer() != null && !level().getServer().isSameThread()) {
			level().getServer().execute(this::executeDisplacement);
			return true;
		}

		BlockPos currentPos = blockPosition();
		
		DisplacementContext ctx = (this.displacementContext != null) 
				? this.displacementContext 
				: new DisplacementContext();

		BlockPos freePos = findNearestFreePos(currentPos, 12, ctx);

		if (freePos != null) {
			BlockState stateToPlace = fallConvert(this.fallTile);
			if (BPO_Remake.hasWPO()) {
				displaceFluid(freePos);
			}
			
			this.level().setBlock(freePos, stateToPlace, 2);
			this.level().levelEvent(2001, freePos, Block.getId(stateToPlace));

			if (isOnFire()) {
				for (Direction dir : Direction.values()) {
					BlockPos pos2 = freePos.relative(dir);
					BlockState state2 = level().getBlockState(pos2);
					if (isValidForReplace(state2)) {
						BlockState firestate = Blocks.FIRE.defaultBlockState().updateShape(Direction.UP, state2,
								level(), pos2, pos2);
						level().setBlock(pos2, firestate, 2);
					}
				}
			}

			this.safeDiscard();
			return true;
		}

		killBreak();
		return false;
	}

	private BlockPos findNearestFreePos(BlockPos start, int maxRadius, DisplacementContext ctx) {
		if (ctx.tryClaim(start, level(), this::isValidForReplace)) {
			return start;
		}

		int configRadius = getMaxShellRadius();
		int limit = Math.min(Math.min(maxRadius, configRadius), ABSOLUTE_MAX_RADIUS);
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

		for (int r = 1; r <= limit; r++) {
			for (int[] off : SHELL_OFFSETS[r]) {
				cursor.set(start.getX() + off[0], start.getY() + off[1], start.getZ() + off[2]);
				if (ctx.tryClaim(cursor, level(), this::isValidForReplace)) {
					return cursor.immutable();
				}
			}
		}
		return null;
	}

	private static int[][][] buildShellOffsets(int maxR) {
		int[][][] shells = new int[maxR + 1][][];
		for (int r = 1; r <= maxR; r++) {
			List<int[]> offsets = new ArrayList<>();
			for (int y = -r; y <= r; y++) {
				for (int x = -r; x <= r; x++) {
					for (int z = -r; z <= r; z++) {
						if (Math.abs(x) == r || Math.abs(y) == r || Math.abs(z) == r) {
							offsets.add(new int[]{x, y, z});
						}
					}
				}
			}
			// Sort by lowest Y first to pack crater bottoms before filling upwards
			offsets.sort(Comparator.comparingInt(o -> o[1]));
			shells[r] = offsets.toArray(new int[0][]);
		}
		return shells;
	}

	public static final class DisplacementContext {
		private final LongOpenHashSet claimed = new LongOpenHashSet();
		private final LongOpenHashSet knownSolid = new LongOpenHashSet();

		public boolean tryClaim(BlockPos pos, Level level, Predicate<BlockState> isValidForReplace) {
			long key = pos.asLong();
			if (claimed.contains(key) || knownSolid.contains(key)) {
				return false;
			}
			if (isValidForReplace.test(level.getBlockState(pos))) {
				claimed.add(key);
				return true;
			}
			knownSolid.add(key);
			return false;
		}
	}

	private void set() {
		if (level().isClientSide) return;

		if (level().getServer() != null && !level().getServer().isSameThread()) {
			level().getServer().execute(this::set);
			return;
		}

		if (this.isRemoved()) return;

		BlockPos blockpos1 = this.blockPosition();
		if (BPO_Remake.hasWPO()) {
			displaceFluid(blockpos1);
		}
		
		this.level().setBlock(blockpos1, this.fallTile, 2);

		if (isOnFire()) {
			for (Direction dir : Direction.values()) {
				BlockPos pos2 = blockpos1.relative(dir);
				BlockState state2 = level().getBlockState(pos2);
				if (isValidForReplace(state2)) {
					BlockState firestate = Blocks.FIRE.defaultBlockState().updateShape(Direction.UP, state2,
							level(), pos2, pos2);
					level().setBlock(pos2, firestate, 2);
				}
			}
		}

		if (this.tileEntityData != null && this.fallTile.hasBlockEntity()) {
			BlockEntity blockEntity = this.level().getBlockEntity(blockpos1);
			if (blockEntity != null) {
				CompoundTag compoundTag = blockEntity.saveWithFullMetadata();

				for (String s : this.tileEntityData.getAllKeys()) {
					Tag tag = this.tileEntityData.get(s);
					if (!"x".equals(s) && !"y".equals(s) && !"z".equals(s)) {
						compoundTag.put(s, tag.copy());
					}
				}
				blockEntity.load(compoundTag);
				blockEntity.setChanged();
			}
		}

		this.safeDiscard();
	}


	private void moveCustom() {
		// Guard: Moving an entity modifies spatial tracking lists (EntitySectionStorage)
		// which MUST occur on the main server thread to prevent null entity crashes.
		if (!level().isClientSide && level().getServer() != null && !level().getServer().isSameThread()) {
			level().getServer().execute(this::moveCustom);
			return;
		}

		Vec3 motion;
		slided = false;

		if (slideDirection == -1) {
			motion = getDeltaMovement();
		} else {
			slided = true;
			Vec3i dir = Direction.from2DDataValue(slideDirection).getNormal();
			motion = new Vec3(dir.getX(), 0, dir.getZ());
			slideDirection = -1;
		}

		Vec3 offset = Vec3.ZERO;
		AABB myBox = this.getBoundingBox();

		if (!level().isClientSide && slideDirection == -1) {
			crm = false;
			Set<AABB> set = wws != null && wws.collisionMap != null 
				? wws.collisionMap.getBoxesExeptE(this, myBox) 
				: new HashSet<>();

			try {
				level().getBlockCollisions(this, myBox).forEach((s) -> {
					set.addAll(s.toAabbs());
				});
			} catch (NullPointerException ignored) {
			}

			for (AABB box : set) {
				if (box.intersects(myBox)) {
					crm = true;
					break;
				}
			}
		}

		if (!this.isNoGravity() && !slided) {
			motion = motion.add(0.0D, -TG, 0.0D);
		}

		Vec3 maxMove = getAllowedMovementV2(motion);
		boolean nZeroM = true;

		if (!maxMove.equals(motion)) {
			Vec3 motion2 = onCollision(motion, maxMove);
			float bounceVal = pars != null ? pars.bounce : 0.0f;
			if (bounceVal > 0 || fallTime < 0 || motion2.lengthSqr() > 1E-8) {
				motion = getAllowedMovementV2(motion2);
				nZeroM = motion.equals(motion2);
			} else {
				motion = motion2;
			}
		}
		
		if (!slided) {
			setDeltaMovement(motion);
		} else {
			setDeltaMovement(0, -0.2, 0);
		}

		BlockPos blockpos = this.getOnPos();
		BlockState blockstate = this.level().getBlockState(blockpos);
		this.checkFallDamage(motion.y, this.onGround(), blockstate, blockpos);

		if (nZeroM) {
			this.setPos(getX() + motion.x + offset.x, getY() + motion.y + offset.y, getZ() + motion.z + offset.z);
		} else {
			this.setPos(getX() + maxMove.x + offset.x, getY() + maxMove.y + offset.y, getZ() + maxMove.z + offset.z);
		}
	}

	private void pushOut() {
		setPos(Math.floor(getX()) + 0.5, Math.floor(getY()), Math.floor(getZ()) + 0.5);
		BlockPos pos = blockPosition();
		if (isValidForReplace(level().getBlockState(pos))) {
			return;
		}
		for (Direction dir : Direction.Plane.HORIZONTAL) {
			BlockPos pos2 = pos.relative(dir);
			BlockState state2 = level().getBlockState(pos2);
			if (isValidForReplace(state2)) {
				setPos(getX() + dir.getStepX(), getY(), getZ() + dir.getStepZ());
				return;
			}
		}
		setPos(getX(), getY() + 1, getZ());
	}

	private void displaceFluid(BlockPos pos) {
		FluidState fs = level().getFluidState(pos);
		if (!fs.isEmpty()) {
			for (int i = 0; i < 20; i++) {
				BlockState state = level().getBlockState(pos);
				if (state.isAir()) {
					level().setBlock(pos, fs.createLegacyBlock(), 2);
					return;
				}

				for (Direction dir : Direction.Plane.HORIZONTAL) {
					BlockPos pos2 = pos.relative(dir);
					BlockState state2 = level().getBlockState(pos2);
					if (state2.isAir()) {
						level().setBlock(pos2, fs.createLegacyBlock(), 2);
						return;
					}
				}
				pos = pos.above();
			}
		}
	}

	private Vec3 onCollision(Vec3 motion, Vec3 maxMove) {
		Vec3 shift = motion.normalize().scale(0.5);
		AABB box = getBoundingBox().move(shift);
		Set<BlockPos> con = BFUtils.getBlockPoses(box);
		Set<BlockPos> con2 = new HashSet<>(con);

		float mass = pars != null ? pars.mass : 100.0f;
		float strength = pars != null ? pars.strength : 1.0f;
		boolean fragile = pars != null ? pars.fragile : false;
		float bounce = pars != null ? pars.bounce : 0.0f;

		double mv2c = motion.lengthSqr() * mass * 4.0E-2;
		
		boolean willBreak = true;
		boolean soft = true;
		double mv2c2 = mv2c;

		for (BlockPos pos : con) {
			BlockState state = level().getBlockState(pos);
			if (state.getCollisionShape(level(), pos).isEmpty()) {
				con2.remove(pos);
				continue;
			}
			BlockPhysicsData par = getParam(state);
			float targetStrength = par != null ? par.strength : 1.0f;
			boolean targetFragile = par != null && par.fragile;

			if (targetStrength >= strength) {
				soft = false;
			}
			if (targetStrength >= mv2c || !targetFragile) {
				willBreak = false;
				break;
			}
			mv2c2 = Math.min(mv2c2, mv2c - targetStrength);
		}

		if (willBreak) {
			for (BlockPos pos : con) {
				if (!level().isClientSide) {
					destroyBlock(pos.immutable(), Blocks.AIR.defaultBlockState());
				}
			}
			if (strength < mv2c && fragile && !soft) {
				killBreak();
				return Vec3.ZERO;
			}
			return getAllowedMovementV2(motion.scale(mv2c2 / mv2c));
		}

		if (strength < mv2c && fragile) {
			killBreak();
			return Vec3.ZERO;
		}

		landConvert(motion.length() * 20);

		double friction = (fallTime < 0) ? 0.0 : 0.5D;

		boolean collideX = motion.x != maxMove.x;
		boolean collideY = motion.y != maxMove.y;
		boolean collideZ = motion.z != maxMove.z;
		this.verticalCollision = collideY;
		this.horizontalCollision = collideX || collideZ;

		float bonk = (fallTime < 0) ? (float) Math.max(bounce, 1.0) : bounce;

		double vx = collideX ? (-inThreadhold(motion.x) * bonk) : motion.x;
		double vy = collideY ? (-inThreadhold(motion.y) * bonk) : motion.y;
		double vz = collideZ ? (-inThreadhold(motion.z) * bonk) : motion.z;

		if (collideX) {
			double deltaLen = Math.abs(maxMove.x);
			vy = applyFriction(vy, deltaLen * friction);
			vz = applyFriction(vz, deltaLen * friction);
		}

		if (collideY) {
			double deltaLen = Math.abs(maxMove.y);
			vx = applyFriction(vx, deltaLen * friction);
			vz = applyFriction(vz, deltaLen * friction);
		}

		if (collideZ) {
			double deltaLen = Math.abs(maxMove.z);
			vy = applyFriction(vy, deltaLen * friction);
			vx = applyFriction(vx, deltaLen * friction);
		}
		this.fall = this.verticalCollision && motion.y < 0;
		
		if (level().isClientSide) {
			if (!onGround() && fall && Math.abs(vy) < BDZ) {
				if (level().getNearestPlayer(getX(), getY(), getZ(), 10, (e) -> true) != null) {
					SoundType soundType = fallTile.getSoundType();
					SoundEvent placeSound = (soundType != null) ? soundType.getPlaceSound() : null;
					if (placeSound != null) {
						level().playLocalSound(getX(), getY(), getZ(), placeSound,
								SoundSource.BLOCKS, 0.55F, 0.8F, true);
					}
				}
			}
		}
		this.setOnGround(fall && Math.abs(vy) < BDZ);
		return new Vec3(vx, vy, vz);
	}

	private double applyFriction(double v, double f) {
		f += 2E-1D;
		double f2 = v >= 0 ? f : -f;
		return Math.abs(v) > f ? v - f2 : 0;
	}

	private double inThreadhold(double d) {
		double d2 = Math.abs(d) > BDZ ? d : 0;
		if (d2 >= TG) {
			d2 -= TG;
		} else if (d2 <= -TG) {
			d2 += TG;
		}
		return d2;
	}

	private Vec3 getAllowedMovementV2(Vec3 vec) {
		AABB aabb;
		if (slided) {
			setPos(Math.round(getX() - 0.5) + 0.5, Math.round(getY()), Math.round(getZ() - 0.5) + 0.5);
			aabb = this.getBoundingBox();
		} else {
			aabb = this.getBoundingBox();
		}
		CollisionContext collisioncontext = CollisionContext.of(this);
		VoxelShape voxelshape = this.level().getWorldBorder().getCollisionShape();
		Stream<VoxelShape> stream = Shapes.joinIsNotEmpty(voxelshape, Shapes.create(aabb.deflate(1.0E-7D)),
				BooleanOp.AND) ? Stream.empty() : Stream.of(voxelshape);

		Stream<VoxelShape> collisionStream;
		if (level().isClientSide || crmTm > 10 || fallTime < 0) {
			collisionStream = stream;
		} else {
			Set<AABB> set = wws != null && wws.collisionMap != null 
				? wws.collisionMap.getBoxesExeptE(this, aabb.expandTowards(vec)) 
				: new HashSet<>();
				
			if (!slided) {
				for (AABB bb : set) {
					if (bb.intersects(aabb)) {
						return Vec3.ZERO;
					}
				}
			}

			Stream<VoxelShape> stream2 = set.stream().map(Shapes::create);
			collisionStream = Stream.concat(stream, stream2);
		}

		return vec.lengthSqr() == 0.0D ? vec
				: collideCustom(vec, aabb, this.level(), collisioncontext, collisionStream);
	}

	public Vec3 collideCustom(Vec3 vec, AABB collisionBox, Level world, CollisionContext context,
			Stream<VoxelShape> potentialHits) {

		List<VoxelShape> allCollisionsList = new java.util.ArrayList<>();
		potentialHits.forEach(allCollisionsList::add);

		Iterable<VoxelShape> blockCollisions = world.getBlockCollisions(this, collisionBox.expandTowards(vec).expandTowards(vec.normalize()));
		for (VoxelShape shape : blockCollisions) {
			VoxelShape filtered = BFUtils.VoxelShapeFilter(shape);
			if (crm && filtered.min(Axis.Y) > collisionBox.maxY) {
				continue;
			}
			allCollisionsList.add(filtered);
		}

		return collideBoundingBox(this, vec, collisionBox, world, allCollisionsList);
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag compound) {
		compound.put("BlockState", NbtUtils.writeBlockState(this.fallTile));
		compound.putInt("Time", this.fallTime);
		if (this.tileEntityData != null) {
			compound.put("TileEntityData", this.tileEntityData);
		}
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag compound) {
		BlockState ns = NbtUtils.readBlockState(this.level().holderLookup(net.minecraft.core.registries.Registries.BLOCK), compound.getCompound("BlockState"));
		if (ns != this.fallTile) {
			this.fallTile = ns;
			refteshPars();
		}

		this.fallTime = compound.getInt("Time");

		if (compound.contains("TileEntityData", 10)) {
			this.tileEntityData = compound.getCompound("TileEntityData");
		}

		if (this.fallTile.isAir()) {
			this.fallTile = Blocks.SAND.defaultBlockState();
		}
	}

	@OnlyIn(Dist.CLIENT)
	public Level getLevelObj() {
		return this.level();
	}

	@OnlyIn(Dist.CLIENT)
	public boolean canRenderOnFire() {
		return isOnFire();
	}

	public void fillCrashReportCategory(CrashReportCategory category) {
		super.fillCrashReportCategory(category);
		category.setDetail("Imitating BlockState", this.fallTile.toString());
	}

	public BlockState getBlockState() {
		return this.fallTile;
	}

	@Override
	public Packet<ClientGamePacketListener> getAddEntityPacket() {
		return NetworkHooks.getEntitySpawningPacket(this);
	}

	@Override
	public void writeSpawnData(FriendlyByteBuf buffer) {
		buffer.writeBoolean(isOnFire());
		buffer.writeByte(slideDirection);
		buffer.writeNbt(NbtUtils.writeBlockState(fallTile));
		buffer.writeNbt(tileEntityData);
		buffer.writeInt(fallTime);
		syncData();
	}

	@Override
	public void readSpawnData(FriendlyByteBuf additionalData) {
		boolean burn = additionalData.readBoolean();
		if (burn) {
			setSecondsOnFire(100);
		}
		slideDirection = additionalData.readByte();
		fallTile = NbtUtils.readBlockState(this.level().holderLookup(net.minecraft.core.registries.Registries.BLOCK), additionalData.readNbt());
		refteshPars();
		tileEntityData = additionalData.readNbt();
		
		if (tileEntityData != null && tileEntityData.contains("id")) {
			te = BlockEntity.loadStatic(blockPosition(), fallTile, tileEntityData);
			if (te != null) {
				te.setLevel(level());
			}
		}
		fallTime = additionalData.readInt();
		slidePos = blockPosition();
		startSlide();
	}

	private BlockPhysicsData getParam(Block b) {
		return BFUtils.getParam(b, blockPosition(), level());
	}

	private BlockPhysicsData getParam(BlockState s) {
		return getParam(s.getBlock());
	}

	private void destroyBlock(BlockPos pos, BlockState forReplace) {
		if (level().isClientSide) return;

		if (level().getServer() != null && !level().getServer().isSameThread()) {
			level().getServer().execute(() -> destroyBlock(pos, forReplace));
			return;
		}

		level().levelEvent(2001, pos, Block.getId(level().getBlockState(pos)));
		level().setBlock(pos, forReplace, 2);
	}

	private void refteshPars() {
		this.pars = getParam(this.fallTile);
		FeatureContainer container = BFUtils.getFeatures(this.fallTile.getBlock());
		this.conv = container != null ? container.get(FeatureContainer.Type.TRANSFORM) : null;
	}

	private void landConvert(double velocity) {
		if (conv != null && conv.onLand() && velocity > conv.landVel) {
			this.fallTile = conv.landState;
			refteshPars();
		}
	}
}