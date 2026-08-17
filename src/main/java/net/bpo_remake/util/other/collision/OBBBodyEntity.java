package net.bpo_remake.util.other.collision;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.Level;
import net.bpo_remake.api.collision.IOBBEntity;
import net.bpo_remake.util.mat.BPOVec3;

public abstract class OBBBodyEntity extends Entity implements IOBBEntity {

	private OBBBody<OBBBodyEntity> body;

	private BPOVec3 momentum = BPOVec3.SINGLE;
	private BPOVec3 spin = BPOVec3.ZERO;
	private BPOVec3 rotation = BPOVec3.ZERO;
	private BPOVec3 com = BPOVec3.ZERO;

	private double mass = 1D;

	public OBBBodyEntity(EntityType<?> entityTypeIn, Level worldIn) {
		super(entityTypeIn, worldIn);
	}

	@Override
	public List<OBB> getBoxes() {
		List<OBB> list = new ArrayList<>();
		list.add(new OBB(getBoundingBox()));
		return list;
	}

	@Override
	public OBBBody<?> getBody() {
		return body;
	}

	@Override
	public BPOVec3 getRotation() {
		return rotation;
	}

	@Override
	public BPOVec3 getSpin() {
		return spin;
	}

	@Override
	public BPOVec3 getMomentum() {
		return momentum;
	}

	@Override
	public BPOVec3 getCOM() {
		return com;
	}

	@Override
	public double getMass() {
		return mass;
	}

	@Override
	public void setRotation(BPOVec3 rotation) {
		this.rotation = rotation;
	}

	@Override
	public void setSpin(BPOVec3 spin) {
		this.spin = spin;
	}

	@Override
	public void setMomentum(BPOVec3 momentum) {
		this.momentum = momentum;
	}

	@Override
	public void setCOM(BPOVec3 com) {
		this.com = com;
	}

	@Override
	public void setMass(double mass) {
		this.mass = mass;
	}

	@Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        if (compound.contains("Mass"))
            mass = compound.getDouble("Mass");

        ListTag listnbt = compound.getList("Rotation3d", 6);
        rotation = new BPOVec3(OBBBody.approxAngle(listnbt.getDouble(0)), OBBBody.approxAngle(listnbt.getDouble(1)),
                OBBBody.approxAngle(listnbt.getDouble(2)));

        listnbt = compound.getList("Spin", 6);
        spin = new BPOVec3(listnbt.getDouble(0), listnbt.getDouble(1), listnbt.getDouble(2));

        listnbt = compound.getList("Momentum", 6);
        momentum = new BPOVec3(listnbt.getDouble(0), listnbt.getDouble(1), listnbt.getDouble(2));

        listnbt = compound.getList("COM", 6);
        com = new BPOVec3(listnbt.getDouble(0), listnbt.getDouble(1), listnbt.getDouble(2));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        compound.put("Rotation3d", this.newDoubleList(rotation.x, rotation.y, rotation.z));
        compound.put("Spin", this.newDoubleList(spin.x, spin.y, spin.z));
        compound.put("Momentum", this.newDoubleList(momentum.x, momentum.y, momentum.z));
        compound.put("COM", this.newDoubleList(com.x, com.y, com.z));

        compound.putDouble("Mass", mass);
    }

}
