package com.zkshogun.zkship.ship;

import com.zkshogun.zkship.registry.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

final class ShipMotion {
	private final ShipEntity ship;
	private Evaluation evaluation;
	private int evaluationTick = Integer.MIN_VALUE;

	ShipMotion(ShipEntity ship) {
		this.ship = ship;
	}

	void simulate() {
		Vec3 motion = ship.getDeltaMovement();
		Entity pilot = ship.getControllingPassenger();
		if (pilot != null && Math.abs(ship.inputForward()) > 0.01F) {
			turnTowardLook(pilot);
			Vec3 forward = ShipMath.rotate(new Vec3(0.0, 0.0, 1.0), pilot.getYRot());
			motion = motion.add(forward.scale(0.035 * ship.inputForward()));
		}
		motion = new Vec3(motion.x * 0.9, motion.y, motion.z * 0.9);
		double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
		if (horizontal > 0.42) {
			double scale = 0.42 / horizontal;
			motion = new Vec3(motion.x * scale, motion.y, motion.z * scale);
		}

		Evaluation sample = evaluation(true);
		if (sample.draft.afloat()) {
			double target = ShipBuoyancy.targetY(sample.meanSurface, sample.draft.depth(), sample.keelLocalY);
			motion = new Vec3(motion.x, (target - ship.getY()) * sample.draft.spring(), motion.z);
		} else {
			motion = motion.add(0.0, -0.06, 0.0);
			if (sample.wet > 0) {
				motion = new Vec3(motion.x, motion.y * 0.82, motion.z);
			}
			if (motion.y < -0.8) {
				motion = new Vec3(motion.x, -0.8, motion.z);
			}
		}
		moveWithCollision(motion);
	}

	boolean isAfloat() {
		return evaluation(false).draft.afloat();
	}

	private Evaluation evaluation(boolean refresh) {
		if (!refresh && evaluationTick == ship.tickCount && evaluation != null) {
			return evaluation;
		}
		int buoyant = 0;
		int heavy = 0;
		for (ShipBlockStorage.Entry entry : ship.storage().entries()) {
			if (entry.state().is(ModTags.BUOYANT)) {
				buoyant++;
			} else {
				heavy++;
			}
		}
		List<BlockPos> bottom = ShipBuoyancy.bottomCells(ship.storage());
		int wet = 0;
		double surfaceSum = 0.0;
		float yaw = ship.getYRot();
		for (BlockPos cell : bottom) {
			Vec3 world = ship.localToWorld(new Vec3(cell.getX(), cell.getY(), cell.getZ()), yaw);
			Double surface = waterSurfaceAt(world.x, world.z, world.y);
			if (surface != null) {
				wet++;
				surfaceSum += surface;
			}
		}
		double meanSurface = wet == 0 ? 0.0 : surfaceSum / wet;
		double support = ShipBuoyancy.support(wet, bottom.size());
		evaluation = new Evaluation(
				ShipBuoyancy.draft(buoyant, heavy, support),
				meanSurface,
				ShipBuoyancy.keelLocalY(bottom),
				wet);
		evaluationTick = ship.tickCount;
		return evaluation;
	}

	private Double waterSurfaceAt(double worldX, double worldZ, double keelY) {
		int x = Mth.floor(worldX);
		int z = Mth.floor(worldZ);
		int y = Mth.floor(keelY);
		Integer start = waterColumnStart(x, y, z);
		if (start == null) {
			return null;
		}
		int top = start;
		for (int i = 0; i < ShipBuoyancy.SURFACE_SCAN; i++) {
			if (!isWater(x, top + 1, z)) {
				break;
			}
			top++;
		}
		BlockPos topPos = new BlockPos(x, top, z);
		FluidState fluid = ship.level().getFluidState(topPos);
		double surface = top + fluid.getHeight(ship.level(), topPos);
		if (!ShipBuoyancy.countsAsWet(keelY, surface, isWater(x, y, z))) {
			return null;
		}
		return surface;
	}

	private Integer waterColumnStart(int x, int y, int z) {
		if (isWater(x, y, z)) {
			return y;
		}
		if (isWater(x, y - 1, z)) {
			return y - 1;
		}
		if (isWater(x, y + 1, z)) {
			return y + 1;
		}
		return null;
	}

	private boolean isWater(int x, int y, int z) {
		return ship.level().getFluidState(new BlockPos(x, y, z)).is(FluidTags.WATER);
	}

	private void moveWithCollision(Vec3 motion) {
		double x = motion.x;
		double y = motion.y;
		double z = motion.z;
		boolean horizontalBlocked = false;
		if (canMove(x, 0.0, 0.0)) {
			ship.setPos(ship.getX() + x, ship.getY(), ship.getZ());
		} else {
			if (Math.abs(x) > 1.0E-4) {
				horizontalBlocked = true;
			}
			x = 0.0;
		}
		if (canMove(0.0, y, 0.0)) {
			ship.setPos(ship.getX(), ship.getY() + y, ship.getZ());
		} else {
			y = 0.0;
		}
		if (canMove(0.0, 0.0, z)) {
			ship.setPos(ship.getX(), ship.getY(), ship.getZ() + z);
		} else {
			if (Math.abs(z) > 1.0E-4) {
				horizontalBlocked = true;
			}
			z = 0.0;
		}
		if (horizontalBlocked && Math.abs(ship.inputForward()) > 0.01F) {
			ship.noteHelmBlocked();
		}
		ship.setDeltaMovement(x, y, z);
		ship.setBoundingBox(ship.makeBoundingBox());
	}

	static float turnScale(double horizontalSpeed) {
		double along = Math.min(1.0, Math.max(0.0, horizontalSpeed) / 0.2);
		return (float) (0.35 + 0.65 * along);
	}

	static float steerToward(float yaw, float desired, double horizontalSpeed) {
		float error = Mth.wrapDegrees(desired - yaw);
		float maxStep = 15.0F * turnScale(horizontalSpeed);
		return yaw + Mth.clamp(error, -maxStep, maxStep);
	}

	private void turnTowardLook(Entity pilot) {
		Vec3 velocity = ship.getDeltaMovement();
		double speed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
		float yawBefore = ship.getYRot();
		float yaw = steerToward(yawBefore, pilot.getYRot(), speed);
		if (Math.abs(Mth.wrapDegrees(yaw - yawBefore)) <= 0.01F) {
			return;
		}
		ship.setYRot(yaw);
		ship.setYHeadRot(yaw);
		if (!ShipCollision.poseBlocked(ship)) {
			return;
		}
		ship.setYRot(yawBefore);
		ship.setYHeadRot(yawBefore);
		if (ShipCollision.poseBlocked(ship)) {
			ship.setYRot(yaw);
			ship.setYHeadRot(yaw);
		}
	}

	private boolean canMove(double dx, double dy, double dz) {
		return !ShipCollision.poseBlocked(ship, dx, dy, dz);
	}

	private record Evaluation(ShipBuoyancy.Draft draft, double meanSurface, int keelLocalY, int wet) {
	}
}
