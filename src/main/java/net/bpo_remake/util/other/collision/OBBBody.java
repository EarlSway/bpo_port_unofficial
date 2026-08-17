package net.bpo_remake.util.other.collision;

import java.util.ArrayList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import net.bpo_remake.util.mat.BPOVec3;
import net.minecraft.world.level.Level;
import net.bpo_remake.api.collision.IOBBEntity;
import net.minecraft.world.phys.Vec3;


import java.util.List;

public class OBBBody<E extends Entity & IOBBEntity> {
	public final E entity;
	private BPOVec3 motion = BPOVec3.ZERO;

	public OBBBody(E entity) {
		this.entity = entity;
	}

	public void tick() {
		Vec3 vanillaMotionVec3 = entity.getDeltaMovement();
		motion = new BPOVec3(vanillaMotionVec3.x, vanillaMotionVec3.y, vanillaMotionVec3.z);	
		//this.center = new BPOVec3(aabb.getCenter());	
		//net.minecraft.world.phys.BPOVec3 vanillaCenter = aabb.getCenter();
		//this.center = new BPOVec3(vanillaCenter.x, vanillaCenter.y, vanillaCenter.z);
		AABB largeBox = entity.getBoundingBox();

		for (OBB obb : entity.getBoxes()) {
			largeBox = largeBox.minmax(obb.aabb);
		}

		BPOVec3 maxMove = getAllowedMovementV3(motion.getMojangD(), largeBox);

		if (maxMove.equals(motion)) {
			move(motion);
		}

	}

	@SuppressWarnings("unused")
	private void setMotion() {
		entity.setDeltaMovement(motion.getMojangD());
	}

	private BPOVec3 getAllowedMovementV3(Vec3 vec, AABB axisalignedbb) {

		CollisionContext collisioncontext = CollisionContext.of(entity);
		VoxelShape voxelshape = entity.level().getWorldBorder().getCollisionShape();
		List<VoxelShape> initialShapes = new ArrayList<>();
		if (!Shapes.joinIsNotEmpty(voxelshape, Shapes.create(axisalignedbb), BooleanOp.AND)) {
			initialShapes.add(voxelshape);
		}

		Vec3 vector3d = vec.lengthSqr() == 0.0D ? vec
				: collideCustom(vec, axisalignedbb, entity.level(), collisioncontext, initialShapes);

		return new BPOVec3(vector3d);
	}

	private Vec3 collideCustom(Vec3 vec, AABB collisionBox, Level world, CollisionContext context,
			List<VoxelShape> potentialHits) {


		List<VoxelShape> combinedList = new ArrayList<>(potentialHits);
		world.getBlockCollisions(entity, collisionBox.expandTowards(vec)).forEach(combinedList::add);
		return Entity.collideBoundingBox(entity, vec, collisionBox, world, combinedList);
	}

	private void move(BPOVec3 move) {
		entity.setPos(entity.getX() + move.x, entity.getY() + move.y, entity.getZ() + move.z);
	}

	public static double approxAngle(double d) {
		double out = d % 360.0;
		if (out > 180.0D) {
			out -= 360.0;
		} else if (out < -180.0D) {
			out += 360.0;
		}
		return out;
	}
}
