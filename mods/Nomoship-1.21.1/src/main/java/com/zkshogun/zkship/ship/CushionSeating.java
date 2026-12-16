package com.zkshogun.zkship.ship;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Seats living entities on free ship cushions or cushion blocks in the world.
 * Each seat is given to at most one rider.
 */
public final class CushionSeating {
	private CushionSeating() {
	}

	public static boolean isSeatVehicle(Entity vehicle) {
		return vehicle instanceof ShipEntity || vehicle instanceof CushionSeat;
	}

	public static int seatNearby(Collection<? extends LivingEntity> riders, ServerLevel level, double radius) {
		if (riders == null || riders.isEmpty() || radius <= 0.0) {
			return 0;
		}
		List<LivingEntity> waiting = new ArrayList<>();
		for (LivingEntity rider : riders) {
			if (rider != null && rider.isAlive() && !rider.isRemoved() && !rider.isPassenger()) {
				waiting.add(rider);
			}
		}
		if (waiting.isEmpty()) {
			return 0;
		}
		AABB area = waiting.getFirst().getBoundingBox();
		for (int i = 1; i < waiting.size(); i++) {
			area = area.minmax(waiting.get(i).getBoundingBox());
		}
		area = area.inflate(radius);
		List<ShipSeat> shipSeats = collectShipSeats(level, area);
		List<BlockPos> worldSeats = collectWorldSeats(level, waiting, radius);
		Set<ShipSeat> claimedShips = new HashSet<>();
		Set<BlockPos> claimedWorld = new HashSet<>();
		double radiusSqr = radius * radius;
		int seated = 0;
		for (LivingEntity rider : waiting) {
			if (rider.isPassenger()) {
				continue;
			}
			ShipSeat ship = nearestShip(rider, shipSeats, claimedShips, radiusSqr);
			BlockPos block = nearestWorld(rider, worldSeats, claimedWorld, radiusSqr);
			double shipDist = ship == null ? Double.POSITIVE_INFINITY : rider.distanceToSqr(ship.world);
			double worldDist = block == null ? Double.POSITIVE_INFINITY : rider.distanceToSqr(CushionBlock.worldSit(block));
			if (ship != null && shipDist <= worldDist) {
				if (ship.ship.mountCushion(rider, ship.local)) {
					claimedShips.add(ship);
					seated++;
					continue;
				}
				if (block != null && CushionSeat.sit(level, block, rider)) {
					claimedWorld.add(block);
					seated++;
				}
			} else if (block != null) {
				if (CushionSeat.sit(level, block, rider)) {
					claimedWorld.add(block);
					seated++;
					continue;
				}
				if (ship != null && ship.ship.mountCushion(rider, ship.local)) {
					claimedShips.add(ship);
					seated++;
				}
			}
		}
		return seated;
	}

	private static List<ShipSeat> collectShipSeats(ServerLevel level, AABB area) {
		List<ShipSeat> seats = new ArrayList<>();
		for (ShipEntity ship : level.getEntitiesOfClass(ShipEntity.class, area)) {
			for (ShipBlockStorage.Entry entry : ship.storage().entries()) {
				if (!(entry.state().getBlock() instanceof CushionBlock) || ship.isCushionOccupied(entry.local())) {
					continue;
				}
				Vec3 world = ship.localToWorld(CushionRiders.feet(entry.local()), ship.getYRot());
				seats.add(new ShipSeat(ship, entry.local(), world));
			}
		}
		return seats;
	}

	private static List<BlockPos> collectWorldSeats(ServerLevel level, List<LivingEntity> riders, double radius) {
		AABB box = riders.getFirst().getBoundingBox();
		for (int i = 1; i < riders.size(); i++) {
			box = box.minmax(riders.get(i).getBoundingBox());
		}
		box = box.inflate(radius);
		int spanX = Mth.floor(box.maxX) - Mth.floor(box.minX) + 1;
		int spanY = Mth.floor(box.maxY) - Mth.floor(box.minY) + 1;
		int spanZ = Mth.floor(box.maxZ) - Mth.floor(box.minZ) + 1;
		if ((long) spanX * spanY * spanZ <= 96L * 96L * 96L) {
			return scanBox(level, box);
		}
		int reach = Mth.ceil(radius);
		List<BlockPos> seats = new ArrayList<>();
		Set<BlockPos> seen = new HashSet<>();
		for (LivingEntity rider : riders) {
			BlockPos origin = rider.blockPosition();
			scanBoxInto(level, origin.offset(-reach, -reach, -reach), origin.offset(reach, reach, reach), seats, seen);
		}
		return seats;
	}

	private static List<BlockPos> scanBox(ServerLevel level, AABB box) {
		List<BlockPos> seats = new ArrayList<>();
		scanBoxInto(
			level,
			new BlockPos(Mth.floor(box.minX), Mth.floor(box.minY), Mth.floor(box.minZ)),
			new BlockPos(Mth.floor(box.maxX), Mth.floor(box.maxY), Mth.floor(box.maxZ)),
			seats,
			null
		);
		return seats;
	}

	private static void scanBoxInto(ServerLevel level, BlockPos min, BlockPos max, List<BlockPos> seats, Set<BlockPos> seen) {
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (int y = min.getY(); y <= max.getY(); y++) {
			for (int x = min.getX(); x <= max.getX(); x++) {
				for (int z = min.getZ(); z <= max.getZ(); z++) {
					cursor.set(x, y, z);
					if (seen != null && seen.contains(cursor)) {
						continue;
					}
					if (!(level.getBlockState(cursor).getBlock() instanceof CushionBlock)) {
						continue;
					}
					BlockPos seat = cursor.immutable();
					if (seen != null) {
						seen.add(seat);
					}
					if (!CushionSeat.isOccupied(level, seat)) {
						seats.add(seat);
					}
				}
			}
		}
	}

	private static ShipSeat nearestShip(LivingEntity rider, List<ShipSeat> seats, Set<ShipSeat> claimed, double radiusSqr) {
		ShipSeat nearest = null;
		double nearestDist = radiusSqr;
		for (ShipSeat seat : seats) {
			if (claimed.contains(seat) || seat.ship.isCushionOccupied(seat.local)) {
				continue;
			}
			double dist = rider.distanceToSqr(seat.world);
			if (dist <= nearestDist) {
				nearestDist = dist;
				nearest = seat;
			}
		}
		return nearest;
	}

	private static BlockPos nearestWorld(LivingEntity rider, List<BlockPos> seats, Set<BlockPos> claimed, double radiusSqr) {
		BlockPos nearest = null;
		double nearestDist = radiusSqr;
		for (BlockPos seat : seats) {
			if (claimed.contains(seat) || CushionSeat.isOccupied(rider.level(), seat)) {
				continue;
			}
			double dist = rider.distanceToSqr(CushionBlock.worldSit(seat));
			if (dist <= nearestDist) {
				nearestDist = dist;
				nearest = seat;
			}
		}
		return nearest;
	}

	private static final class ShipSeat {
		private final ShipEntity ship;
		private final BlockPos local;
		private final Vec3 world;

		private ShipSeat(ShipEntity ship, BlockPos local, Vec3 world) {
			this.ship = ship;
			this.local = local;
			this.world = world;
		}

		@Override
		public boolean equals(Object other) {
			if (this == other) {
				return true;
			}
			if (!(other instanceof ShipSeat seat)) {
				return false;
			}
			return ship.getId() == seat.ship.getId() && local.equals(seat.local);
		}

		@Override
		public int hashCode() {
			return 31 * ship.getId() + local.hashCode();
		}
	}
}
