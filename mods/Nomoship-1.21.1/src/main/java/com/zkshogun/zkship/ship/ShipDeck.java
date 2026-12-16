package com.zkshogun.zkship.ship;

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ShipDeck {
	private static final double STEP = 0.6;
	private static final double SNAP_BELOW = 1.25;
	private static final double FIND_BELOW = 4.0;
	private static final double HALF_WIDTH = 0.3;
	private static final double BODY_INSET = 0.05;
	private static final double BODY_HEIGHT = 1.8;
	static final int TRUST_TICKS = 40;
	private static final Map<Player, Anchor> ANCHORS = new WeakHashMap<>();
	private static final Map<Player, Integer> TRUST_UNTIL = new WeakHashMap<>();

	private ShipDeck() {
	}

	public static void supportPlayers(ShipEntity ship, Vec3 shipFrom, float yawFrom) {
		AABB area = ship.getBoundingBox().inflate(1.0, 2.0, 1.0);
		boolean client = ship.level().isClientSide();
		for (Player player : ship.level().getEntitiesOfClass(Player.class, area)) {
			if (player.isSpectator()) {
				continue;
			}
			if (player.getVehicle() == ship) {
				release(player, ship.getId());
				continue;
			}
			if (client && !player.isLocalPlayer()) {
				continue;
			}
			support(ship, player, shipFrom, yawFrom);
		}
	}

	public static Vec3 carryWorld(
			double anchorX,
			double anchorZ,
			Vec3 shipFrom,
			float yawFrom,
			Vec3 shipNow,
			float yawNow,
			Vec3 sent) {
		Vec3 anchor = new Vec3(anchorX, 0.0, anchorZ);
		Vec3 uncarried = shipFrom.add(ShipMath.rotate(anchor, yawFrom));
		Vec3 carried = shipNow.add(ShipMath.rotate(anchor, yawNow));
		if (sent.distanceToSqr(carried) <= sent.distanceToSqr(uncarried)) {
			return sent;
		}
		return carried.add(sent.subtract(uncarried));
	}

	public static Optional<Double> deckSurface(ShipBlockStorage storage, double localX, double localZ, double feetLocalY) {
		int bx = Mth.floor(localX + 0.5);
		int bz = Mth.floor(localZ + 0.5);
		int minY = Mth.floor(feetLocalY - FIND_BELOW);
		int maxY = Mth.floor(feetLocalY + STEP);
		double[] best = {Double.NaN};
		storage.forEachInBox(bx, minY, bz, bx, maxY, bz, entry -> {
			VoxelShape shape = ShipCollision.collisionShape(entry.state());
			if (shape.isEmpty()) {
				return;
			}
			double top = entry.local().getY() + shape.max(Direction.Axis.Y);
			if (top <= feetLocalY + STEP && top >= feetLocalY - FIND_BELOW && (Double.isNaN(best[0]) || top > best[0])) {
				best[0] = top;
			}
		});
		return Double.isNaN(best[0]) ? Optional.empty() : Optional.of(best[0]);
	}

	public static boolean bodyIntersects(ShipBlockStorage storage, double localX, double localZ, double feetLocalY) {
		return smallestPush(storage, bodyBox(localX, localZ, feetLocalY)) != null;
	}

	public static Vec3 separateBody(ShipBlockStorage storage, double localX, double localZ, double feetLocalY) {
		double x = localX;
		double z = localZ;
		double y = feetLocalY;
		for (int attempt = 0; attempt < 4; attempt++) {
			double[] push = smallestPush(storage, bodyBox(x, z, y));
			if (push == null) {
				return new Vec3(x, y, z);
			}
			x += push[0];
			y += push[1];
			z += push[2];
		}
		if (smallestPush(storage, bodyBox(x, z, y)) != null) {
			return null;
		}
		return new Vec3(x, y, z);
	}

	public static void trust(Player player) {
		TRUST_UNTIL.put(player, trustDeadline(player.tickCount));
	}

	public static boolean trustsMovement(Player player) {
		Integer until = TRUST_UNTIL.get(player);
		if (!withinTrust(player.tickCount, until)) {
			if (until != null) {
				TRUST_UNTIL.remove(player);
			}
			return false;
		}
		return true;
	}

	static int trustDeadline(int tick) {
		return tick + TRUST_TICKS;
	}

	static boolean withinTrust(int tick, Integer until) {
		return until != null && tick <= until;
	}

	private static void support(ShipEntity ship, Player player, Vec3 shipFrom, float yawFrom) {
		if (claimedByOther(ship, player)) {
			return;
		}
		Anchor held = anchorFor(ship, player);
		Vec3 shipNow = ship.position();
		float yawNow = ship.getYRot();
		LocalFeet place = locate(held, shipFrom, yawFrom, shipNow, yawNow, player.position());
		Optional<Double> deck = deckSurface(ship.storage(), place.x, place.z, place.y);
		if (deck.isPresent()) {
			double deckWorldY = shipNow.y + deck.get();
			boolean near = player.getY() >= deckWorldY - SNAP_BELOW && player.getY() <= deckWorldY + 2.0;
			if (!near && held == null) {
				return;
			}
		}
		if (deck.isEmpty()) {
			leave(ship, player, held);
			return;
		}
		Vec3 separated = separateBody(ship.storage(), place.x, place.z, place.y);
		if (separated == null) {
			if (held == null) {
				return;
			}
			place = new LocalFeet(held.x, held.z, place.y);
			deck = deckSurface(ship.storage(), place.x, place.z, place.y);
		} else {
			Optional<Double> shifted = deckSurface(ship.storage(), separated.x, separated.z, separated.y);
			if (shifted.isPresent()) {
				place = new LocalFeet(separated.x, separated.z, separated.y);
				deck = shifted;
			} else if (held != null) {
				place = new LocalFeet(held.x, held.z, place.y);
				deck = deckSurface(ship.storage(), place.x, place.z, place.y);
			} else {
				return;
			}
		}
		if (deck.isEmpty()) {
			leave(ship, player, held);
			return;
		}
		Vec3 placed = shipNow.add(ShipMath.rotate(new Vec3(place.x, 0.0, place.z), yawNow));
		double deckWorldY = shipNow.y + deck.get();
		boolean rising = player.getDeltaMovement().y > 0.08;
		boolean snap = !rising && player.getY() <= deckWorldY + STEP && player.getY() >= deckWorldY - SNAP_BELOW;
		double worldY = snap ? deckWorldY : shipNow.y + place.y;
		player.setPos(placed.x, worldY, placed.z);
		if (snap) {
			player.setOnGround(true);
			player.resetFallDistance();
			Vec3 velocity = player.getDeltaMovement();
			player.setDeltaMovement(velocity.x, 0.0, velocity.z);
		}
		ANCHORS.put(player, new Anchor(ship.getId(), place.x, place.z, ship.tickCount));
		if (!ship.level().isClientSide()) {
			trust(player);
		}
	}

	private static void leave(ShipEntity ship, Player player, Anchor held) {
		if (held != null && !ship.level().isClientSide()) {
			trust(player);
		}
		release(player, ship.getId());
	}

	private static boolean claimedByOther(ShipEntity ship, Player player) {
		Anchor held = ANCHORS.get(player);
		if (held == null || held.shipId == ship.getId()) {
			return false;
		}
		Entity other = ship.level().getEntity(held.shipId);
		if (other instanceof ShipEntity otherShip && otherShip.getBoundingBox().inflate(1.0, 2.0, 1.0).contains(player.getX(), player.getY(), player.getZ())) {
			return true;
		}
		ANCHORS.remove(player);
		return false;
	}

	private static Anchor anchorFor(ShipEntity ship, Player player) {
		Anchor held = ANCHORS.get(player);
		if (held == null || held.shipId != ship.getId()) {
			return null;
		}
		if (ship.tickCount - held.tick > 1) {
			ANCHORS.remove(player);
			return null;
		}
		return held;
	}

	private static void release(Player player, int shipId) {
		Anchor held = ANCHORS.get(player);
		if (held != null && held.shipId == shipId) {
			ANCHORS.remove(player);
		}
	}

	private static LocalFeet locate(Anchor held, Vec3 shipFrom, float yawFrom, Vec3 shipNow, float yawNow, Vec3 sent) {
		if (held == null) {
			Vec3 local = ShipMath.inverse(sent.subtract(shipFrom), yawFrom);
			return new LocalFeet(local.x, local.z, sent.y - shipFrom.y);
		}
		Vec3 target = carryWorld(held.x, held.z, shipFrom, yawFrom, shipNow, yawNow, sent);
		Vec3 local = ShipMath.inverse(target.subtract(shipNow), yawNow);
		return new LocalFeet(local.x, local.z, target.y - shipNow.y);
	}

	private static AABB bodyBox(double localX, double localZ, double feetLocalY) {
		return new AABB(
				localX - HALF_WIDTH,
				feetLocalY + BODY_INSET,
				localZ - HALF_WIDTH,
				localX + HALF_WIDTH,
				feetLocalY + BODY_HEIGHT,
				localZ + HALF_WIDTH);
	}

	private static double[] smallestPush(ShipBlockStorage storage, AABB body) {
		int minX = Mth.floor(body.minX + 0.5);
		int maxX = Mth.floor(body.maxX - 1.0E-4 + 0.5);
		int minY = Mth.floor(body.minY);
		int maxY = Mth.floor(body.maxY - 1.0E-4);
		int minZ = Mth.floor(body.minZ + 0.5);
		int maxZ = Mth.floor(body.maxZ - 1.0E-4 + 0.5);
		double[] best = {Double.POSITIVE_INFINITY, 0.0, 0.0, 0.0};
		storage.forEachInBox(minX, minY, minZ, maxX, maxY, maxZ, entry -> {
			for (AABB box : ShipCollision.localBoxes(entry)) {
				if (!body.intersects(box)) {
					continue;
				}
				double overlapX = overlap(body.minX, body.maxX, box.minX, box.maxX);
				double overlapY = overlap(body.minY, body.maxY, box.minY, box.maxY);
				double overlapZ = overlap(body.minZ, body.maxZ, box.minZ, box.maxZ);
				if (overlapX <= overlapY && overlapX <= overlapZ && overlapX < best[0]) {
					best[0] = overlapX;
					double direction = body.getCenter().x >= box.getCenter().x ? 1.0 : -1.0;
					best[1] = direction * (overlapX + 1.0E-4);
					best[2] = 0.0;
					best[3] = 0.0;
				} else if (overlapY <= overlapX && overlapY <= overlapZ && overlapY < best[0]) {
					best[0] = overlapY;
					double direction = body.getCenter().y >= box.getCenter().y ? 1.0 : -1.0;
					best[1] = 0.0;
					best[2] = direction * (overlapY + 1.0E-4);
					best[3] = 0.0;
				} else if (overlapZ <= overlapX && overlapZ <= overlapY && overlapZ < best[0]) {
					best[0] = overlapZ;
					double direction = body.getCenter().z >= box.getCenter().z ? 1.0 : -1.0;
					best[1] = 0.0;
					best[2] = 0.0;
					best[3] = direction * (overlapZ + 1.0E-4);
				}
			}
		});
		if (best[0] == Double.POSITIVE_INFINITY) {
			return null;
		}
		return new double[] {best[1], best[2], best[3]};
	}

	private static double overlap(double minA, double maxA, double minB, double maxB) {
		return Math.min(maxA, maxB) - Math.max(minA, minB);
	}

	private record Anchor(int shipId, double x, double z, int tick) {
	}

	private record LocalFeet(double x, double z, double y) {
	}
}
