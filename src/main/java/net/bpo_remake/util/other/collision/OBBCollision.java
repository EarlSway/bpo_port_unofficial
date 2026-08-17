package net.bpo_remake.util.other.collision;

import java.util.Arrays;

import org.apache.commons.lang3.ArrayUtils;

import net.minecraft.world.phys.AABB;
import net.bpo_remake.util.mat.BPOVec3;

public class OBBCollision {
	
	public static BPOVec3 OBB2AABBColide(OBB obb, AABB aabb) {
		return OBB2OBBColide(obb, new OBB(aabb));
	}

	public static BPOVec3 OBB2OBBColide(OBB obb1, OBB obb2) {
		BPOVec3[] normals = ArrayUtils.addAll(obb1.normals, obb2.normals);
		BPOVec3[] points1 = obb1.normals;
		BPOVec3[] points2 = obb2.normals;

		return IntersectionOfProj(points1, points2, normals);
	}

	private static void ProjAxis(Proj proj, BPOVec3[] points, BPOVec3 normal) {
		proj.max = points[0].ProjOnNormalized(normal);
		proj.min = proj.max;
		for (BPOVec3 point : points) {
			double tmp = point.ProjOnNormalized(normal);
			if (tmp > proj.max) {
				proj.max = tmp;
			}
			if (tmp < proj.min) {
				proj.min = tmp;
			}
		}
	}

	private static BPOVec3 IntersectionOfProj(BPOVec3[] a, BPOVec3[] b, BPOVec3[] normals) {

		BPOVec3 norm = new BPOVec3(Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE);

		for (BPOVec3 normal : normals) {
			Proj projA = new Proj();
			ProjAxis(projA, a, normal);
			Proj projB = new Proj();
			ProjAxis(projB, a, normal);

			double[] points = { projA.min, projA.max, projB.min, projB.max };
			Arrays.sort(points);

			double sum = (projA.max - projA.min) + (projB.max - projB.min);
			double len = Math.abs(points[3] - points[0]);

			if (sum <= len) {
				return BPOVec3.ZERO;
			}

			double dl = Math.abs(points[2] - points[1]);
			if (dl < norm.length()) {
				norm = normal.scale(dl);
			}
		}
		return norm;
	}

	private static class Proj {
		public double max = 0;
		public double min = 0;
	}
}