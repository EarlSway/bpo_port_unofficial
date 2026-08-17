package net.bpo_remake.api.collision;

import java.util.List;

import net.bpo_remake.util.mat.BPOVec3;
import net.bpo_remake.util.other.collision.OBB;
import net.bpo_remake.util.other.collision.OBBBody;

public interface IOBBEntity {

	public List<OBB> getBoxes();
	public OBBBody<?> getBody();

	public BPOVec3 getRotation();
	public BPOVec3 getCOM();
	public BPOVec3 getSpin();
	public BPOVec3 getMomentum();
	public double getMass();

	public void setRotation(BPOVec3 rotation);
	public void setCOM(BPOVec3 com);
	public void setSpin(BPOVec3 spin);
	public void setMomentum(BPOVec3 momentum);
	public void setMass(double mass);
	
	default public void tickBody() {
		getBody().tick();
	}

	default public void addRotation(BPOVec3 rotation) {
		setRotation(getRotation().add(rotation));
	}

	default public void addSpin(BPOVec3 spin) {
		setSpin(getSpin().add(spin));
	}
}
