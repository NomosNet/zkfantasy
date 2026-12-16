package com.zkshogun.zkship.ship;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class ShipRaycast {
	public record Hit(BlockPos local, Direction face, Vec3 localHit) {
	}

	private ShipRaycast() {
	}

	public static Hit fromPlayer(ShipEntity ship, Player player, double reach) {
		Vec3 start = player.getEyePosition();
		Vec3 end = start.add(player.getViewVector(1.0F).scale(reach));
		return clip(ship, start, end);
	}

	public static Hit clip(ShipEntity ship, Vec3 worldStart, Vec3 worldEnd) {
		float yaw = ship.getYRot();
		Vec3 start = ship.worldToLocal(worldStart, yaw);
		Vec3 end = ship.worldToLocal(worldEnd, yaw);
		return clip(ship.storage(), start, end);
	}

	public static Hit clip(ShipBlockStorage storage, Vec3 localStart, Vec3 localEnd) {
		double x = localStart.x + 0.5;
		double y = localStart.y;
		double z = localStart.z + 0.5;
		double dx = (localEnd.x + 0.5) - x;
		double dy = localEnd.y - y;
		double dz = (localEnd.z + 0.5) - z;
		double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (length < 1.0E-6) {
			return null;
		}
		dx /= length;
		dy /= length;
		dz /= length;

		int bx = Mth.floor(x);
		int by = Mth.floor(y);
		int bz = Mth.floor(z);
		int stepX = dx > 0 ? 1 : -1;
		int stepY = dy > 0 ? 1 : -1;
		int stepZ = dz > 0 ? 1 : -1;
		double tDeltaX = dx == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dx);
		double tDeltaY = dy == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dy);
		double tDeltaZ = dz == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / dz);
		double tMaxX = nextBoundary(x, dx, bx, stepX, tDeltaX);
		double tMaxY = nextBoundary(y, dy, by, stepY, tDeltaY);
		double tMaxZ = nextBoundary(z, dz, bz, stepZ, tDeltaZ);
		double traveled = 0.0;
		Direction face = Direction.UP;
		for (int i = 0; i < 96 && traveled <= length; i++) {
			BlockPos pos = new BlockPos(bx, by, bz);
			if (storage.contains(pos)) {
				return new Hit(pos, face, new Vec3(x + dx * traveled - 0.5, y + dy * traveled, z + dz * traveled - 0.5));
			}
			if (tMaxX < tMaxY && tMaxX < tMaxZ) {
				bx += stepX;
				traveled = tMaxX;
				tMaxX += tDeltaX;
				face = stepX > 0 ? Direction.WEST : Direction.EAST;
			} else if (tMaxY < tMaxZ) {
				by += stepY;
				traveled = tMaxY;
				tMaxY += tDeltaY;
				face = stepY > 0 ? Direction.DOWN : Direction.UP;
			} else {
				bz += stepZ;
				traveled = tMaxZ;
				tMaxZ += tDeltaZ;
				face = stepZ > 0 ? Direction.NORTH : Direction.SOUTH;
			}
		}
		return null;
	}

	private static double nextBoundary(double value, double delta, int block, int step, double tDelta) {
		if (delta == 0) {
			return Double.POSITIVE_INFINITY;
		}
		double boundary = step > 0 ? block + 1.0 : block;
		return (boundary - value) / delta;
	}
}
