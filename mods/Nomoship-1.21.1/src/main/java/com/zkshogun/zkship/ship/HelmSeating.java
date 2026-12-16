package com.zkshogun.zkship.ship;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Finds a free helm and lets a living entity steer it.
 * Cushion riders stay passengers; the pilot is the passenger who is not on a cushion.
 */
public final class HelmSeating {
	private HelmSeating() {
	}

	public static boolean isHelmPilot(Entity entity) {
		return entity != null
			&& entity.getVehicle() instanceof ShipEntity ship
			&& ship.getControllingPassenger() == entity;
	}

	public static boolean shipNearby(ServerLevel level, Vec3 origin, double radius) {
		return nearestShip(level, origin, radius, false) != null;
	}

	@Nullable
	public static Vec3 nearestFreeHelm(ServerLevel level, Vec3 origin, double radius) {
		ShipEntity ship = nearestShip(level, origin, radius, true);
		return ship == null ? null : ship.helmSeatWorld();
	}

	public static boolean claimNearby(LivingEntity rider, double reach) {
		if (rider == null || rider.isPassenger() || !(rider.level() instanceof ServerLevel level) || reach <= 0.0) {
			return false;
		}
		ShipEntity ship = nearestShip(level, rider.position(), reach, true);
		return ship != null && ship.claimHelm(rider);
	}

	public static void steer(LivingEntity pilot, float forward) {
		if (pilot != null && pilot.getVehicle() instanceof ShipEntity ship && ship.getControllingPassenger() == pilot) {
			ship.setInput(forward, 0.0F);
		}
	}

	public static void release(LivingEntity pilot) {
		if (isHelmPilot(pilot)) {
			pilot.stopRiding();
		}
	}

	@Nullable
	private static ShipEntity nearestShip(ServerLevel level, Vec3 origin, double radius, boolean freeHelm) {
		if (level == null || origin == null || radius <= 0.0) {
			return null;
		}
		double radiusSqr = radius * radius;
		ShipEntity nearest = null;
		double nearestDist = radiusSqr;
		for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, new AABB(origin, origin).inflate(radius))) {
			if (freeHelm && ship.getControllingPassenger() != null) {
				continue;
			}
			double dist = origin.distanceToSqr(ship.helmSeatWorld());
			if (dist <= nearestDist) {
				nearestDist = dist;
				nearest = ship;
			}
		}
		return nearest;
	}
}
