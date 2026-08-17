package net.bpo_remake.util.other.collision;

import net.minecraft.world.phys.AABB;
import net.bpo_remake.util.mat.Matrix3;
import net.bpo_remake.util.mat.BPOVec3;

public class OBB {
	public final BPOVec3 center;

	public final BPOVec3[] points;
	public final BPOVec3[] normals;

	public final AABB aabb;

	public OBB(AABB aabb, Matrix3 matrix) {
		net.minecraft.world.phys.Vec3 vanillaCenter = aabb.getCenter();
		this.center = new BPOVec3(vanillaCenter.x, vanillaCenter.y, vanillaCenter.z);

		double xs2 = (aabb.maxX - aabb.minX) / 2;
		double ys2 = (aabb.maxY - aabb.minY) / 2;
		double zs2 = (aabb.maxZ - aabb.minZ) / 2;

		BPOVec3 a = new BPOVec3(aabb.maxX - aabb.minX, 0, 0).transform(matrix);
		BPOVec3 b = new BPOVec3(0, aabb.maxY - aabb.minX, 0).transform(matrix);
		BPOVec3 c = new BPOVec3(0, 0, aabb.maxZ - aabb.minZ).transform(matrix);

		BPOVec3[] points = new BPOVec3[8];
		points[0] = new BPOVec3(xs2, ys2, zs2).transform(matrix).add(center);
		points[1] = new BPOVec3(-xs2, ys2, zs2).transform(matrix).add(center);
		points[2] = new BPOVec3(-xs2, -ys2, zs2).transform(matrix).add(center);
		points[3] = new BPOVec3(-xs2, -ys2, -zs2).transform(matrix).add(center);

		points[4] = new BPOVec3(xs2, ys2, -zs2).transform(matrix).add(center);
		points[5] = new BPOVec3(xs2, -ys2, -zs2).transform(matrix).add(center);
		points[6] = new BPOVec3(-xs2, ys2, -zs2).transform(matrix).add(center);
		points[7] = new BPOVec3(xs2, -ys2, zs2).transform(matrix).add(center);
		this.points = points;

		BPOVec3[] norms = new BPOVec3[6];
		norms[0] = a.crossProduct(b).normalize();
		norms[1] = b.crossProduct(c).normalize();
		norms[2] = c.crossProduct(a).normalize();
		norms[3] = norms[0].inverse();
		norms[4] = norms[1].inverse();
		norms[5] = norms[2].inverse();
		normals = norms;
		//for (BPOVec3 v : points)
		//System.out.println(v);
		this.aabb = getAABB();
	}

	public OBB(AABB aabb) {
		net.minecraft.world.phys.Vec3 vanillaCenter = aabb.getCenter();
		this.center = new BPOVec3(vanillaCenter.x, vanillaCenter.y, vanillaCenter.z);
		
		BPOVec3[] points = new BPOVec3[8];
		points[0] = new BPOVec3(aabb.maxX, aabb.maxY, aabb.maxZ);
		points[1] = new BPOVec3(aabb.minX, aabb.maxY, aabb.maxZ);
		points[2] = new BPOVec3(aabb.minX, aabb.minY, aabb.maxZ);
		points[3] = new BPOVec3(aabb.minX, aabb.minY, aabb.minZ);

		points[4] = new BPOVec3(aabb.maxX, aabb.minY, aabb.minZ);
		points[5] = new BPOVec3(aabb.maxX, aabb.maxY, aabb.minZ);
		points[6] = new BPOVec3(aabb.minX, aabb.maxY, aabb.minZ);
		points[7] = new BPOVec3(aabb.maxX, aabb.minY, aabb.maxZ);
		this.points = points;

		BPOVec3[] norms = new BPOVec3[6];
		norms[0] = BPOVec3.ZP;
		norms[1] = BPOVec3.XP;
		norms[2] = BPOVec3.YP;
		norms[3] = BPOVec3.ZN;
		norms[4] = BPOVec3.XN;
		norms[5] = BPOVec3.YN;
		normals = norms;
		//for (BPOVec3 v : points)
		//System.out.println(v);
		//System.out.println(aabb.maxX);
		this.aabb = aabb;
	}

	private AABB getAABB() {
		double minX = Double.POSITIVE_INFINITY;
		double maxX = Double.NEGATIVE_INFINITY;
		double minY = Double.POSITIVE_INFINITY;
		double maxY = Double.NEGATIVE_INFINITY;
		double minZ = Double.POSITIVE_INFINITY;
		double maxZ = Double.NEGATIVE_INFINITY;

		for (BPOVec3 point : points) {
			minX = Math.min(minX, point.x);
			minY = Math.min(minY, point.y);
			minZ = Math.min(minZ, point.z);
			maxX = Math.max(maxX, point.x);
			maxY = Math.max(maxY, point.y);
			maxZ = Math.max(maxZ, point.z);
		}

		return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
	}
}