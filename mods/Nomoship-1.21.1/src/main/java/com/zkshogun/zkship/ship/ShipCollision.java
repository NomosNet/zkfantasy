package com.zkshogun.zkship.ship;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ShipCollision {
	private ShipCollision() {
	}

	public static boolean poseBlocked(ShipEntity ship) {
		return poseBlocked(ship, 0.0, 0.0, 0.0);
	}

	public static boolean poseBlocked(ShipEntity ship, double dx, double dy, double dz) {
		Vec3 origin = ship.position().add(dx, dy, dz);
		float yaw = ship.getYRot();
		if (hitsWorld(ship, origin, yaw)) {
			return true;
		}
		AABB broad = ship.getBoundingBox().move(dx, dy, dz);
		for (ShipEntity other : ship.level().getEntitiesOfClass(ShipEntity.class, broad, candidate -> candidate != ship)) {
			if (hullsOverlap(ship.storage(), origin, yaw, other.storage(), other.position(), other.getYRot())) {
				return true;
			}
		}
		return false;
	}

	public static boolean hullsOverlap(
			ShipBlockStorage first,
			Vec3 firstPos,
			float firstYaw,
			ShipBlockStorage second,
			Vec3 secondPos,
			float secondYaw) {
		ShipBlockStorage probe = first.size() <= second.size() ? first : second;
		ShipBlockStorage target = probe == first ? second : first;
		Vec3 probePos = probe == first ? firstPos : secondPos;
		float probeYaw = probe == first ? firstYaw : secondYaw;
		Vec3 targetPos = probe == first ? secondPos : firstPos;
		float targetYaw = probe == first ? secondYaw : firstYaw;
		for (ShipBlockStorage.Entry entry : probe.entries()) {
			for (AABB local : localBoxes(entry)) {
				AABB world = toWorld(local, probePos, probeYaw);
				if (intersectsStorage(world, target, targetPos, targetYaw)) {
					return true;
				}
			}
		}
		return false;
	}

	static List<AABB> localBoxes(ShipBlockStorage.Entry entry) {
		VoxelShape shape = collisionShape(entry.state());
		if (shape.isEmpty()) {
			return List.of();
		}
		BlockPos pos = entry.local();
		double offsetX = pos.getX() - 0.5;
		double offsetY = pos.getY();
		double offsetZ = pos.getZ() - 0.5;
		List<AABB> boxes = new ArrayList<>();
		for (AABB box : shape.toAabbs()) {
			boxes.add(box.move(offsetX, offsetY, offsetZ));
		}
		return boxes;
	}

	static VoxelShape collisionShape(BlockState state) {
		return state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
	}

	private static boolean hitsWorld(ShipEntity ship, Vec3 origin, float yaw) {
		for (ShipBlockStorage.Entry entry : ship.storage().entries()) {
			for (AABB local : localBoxes(entry)) {
				AABB world = toWorld(local, origin, yaw).deflate(1.0E-4);
				if (world.getXsize() <= 0.0 || world.getYsize() <= 0.0 || world.getZsize() <= 0.0) {
					continue;
				}
				if (!ship.level().noCollision(ship, world)) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean intersectsStorage(AABB worldBox, ShipBlockStorage storage, Vec3 origin, float yaw) {
		AABB local = toLocal(worldBox, origin, yaw);
		int minX = Mth.floor(local.minX + 0.5);
		int maxX = Mth.floor(local.maxX - 1.0E-4 + 0.5);
		int minY = Mth.floor(local.minY);
		int maxY = Mth.floor(local.maxY - 1.0E-4);
		int minZ = Mth.floor(local.minZ + 0.5);
		int maxZ = Mth.floor(local.maxZ - 1.0E-4 + 0.5);
		boolean[] hit = {false};
		storage.forEachInBox(minX, minY, minZ, maxX, maxY, maxZ, entry -> {
			if (hit[0]) {
				return;
			}
			for (AABB shape : localBoxes(entry)) {
				if (worldBox.intersects(toWorld(shape, origin, yaw))) {
					hit[0] = true;
					return;
				}
			}
		});
		return hit[0];
	}

	static AABB toWorld(AABB local, Vec3 origin, float yaw) {
		return bounds(local, corner -> origin.add(ShipMath.rotate(corner, yaw)));
	}

	private static AABB toLocal(AABB world, Vec3 origin, float yaw) {
		return bounds(world, corner -> ShipMath.inverse(corner.subtract(origin), yaw));
	}

	private static AABB bounds(AABB box, java.util.function.Function<Vec3, Vec3> map) {
		double minX = Double.POSITIVE_INFINITY;
		double minY = Double.POSITIVE_INFINITY;
		double minZ = Double.POSITIVE_INFINITY;
		double maxX = Double.NEGATIVE_INFINITY;
		double maxY = Double.NEGATIVE_INFINITY;
		double maxZ = Double.NEGATIVE_INFINITY;
		double[] xs = {box.minX, box.maxX};
		double[] ys = {box.minY, box.maxY};
		double[] zs = {box.minZ, box.maxZ};
		for (double x : xs) {
			for (double y : ys) {
				for (double z : zs) {
					Vec3 mapped = map.apply(new Vec3(x, y, z));
					minX = Math.min(minX, mapped.x);
					minY = Math.min(minY, mapped.y);
					minZ = Math.min(minZ, mapped.z);
					maxX = Math.max(maxX, mapped.x);
					maxY = Math.max(maxY, mapped.y);
					maxZ = Math.max(maxZ, mapped.z);
				}
			}
		}
		return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
	}
}
