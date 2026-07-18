package com.pvpsense.util;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Ballistic forward-simulation shared by the projectile-prediction modules
 * (ProjectileTracker, PotionAimPredictor). Each tick: velocity *= drag, velocity.y -= gravity,
 * pos += velocity — the same integration vanilla projectiles use — until a solid block or maxTicks.
 */
public final class TrajectorySim {

	private TrajectorySim() {
	}

	public record Result(List<Vec3d> points, Vec3d impact, boolean hitBlock) {
	}

	public static Result simulate(World world, Vec3d start, Vec3d velocity, double gravity, double drag, int maxTicks) {
		List<Vec3d> points = new ArrayList<>();
		Vec3d pos = start;
		Vec3d vel = velocity;
		points.add(pos);

		for (int i = 0; i < maxTicks; i++) {
			vel = vel.multiply(drag).subtract(0, gravity, 0);
			Vec3d next = pos.add(vel);
			BlockPos bp = BlockPos.ofFloored(next);
			if (!world.getBlockState(bp).getCollisionShape(world, bp).isEmpty()) {
				points.add(next);
				return new Result(points, next, true);
			}
			pos = next;
			points.add(pos);
		}
		return new Result(points, pos, false);
	}
}
