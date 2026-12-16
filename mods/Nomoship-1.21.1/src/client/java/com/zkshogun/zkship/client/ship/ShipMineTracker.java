package com.zkshogun.zkship.client.ship;

import com.zkshogun.zkship.network.ShipMinePayload;
import com.zkshogun.zkship.ship.ShipEntity;
import com.zkshogun.zkship.ship.ShipMining;
import com.zkshogun.zkship.ship.ShipRaycast;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class ShipMineTracker {
	private static final double REACH = 6.0;

	private static int entityId = -1;
	private static BlockPos local = BlockPos.ZERO;
	private static BlockState state;
	private static float progress;

	private ShipMineTracker() {
	}

	public record Crack(BlockPos local, BlockState state, float progress) {
	}

	public static void reset() {
		entityId = -1;
		state = null;
		progress = 0.0F;
	}

	public static Crack crackFor(ShipEntity ship) {
		if (state == null || progress <= 0.0F || ship.getId() != entityId) {
			return null;
		}
		return new Crack(local, state, progress);
	}

	public static void tick(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || client.level == null || client.getConnection() == null) {
			reset();
			return;
		}
		if (client.screen != null || player.isUsingItem() || player.isSpectator() || !client.options.keyAttack.isDown()) {
			reset();
			return;
		}
		Aim aim = aim(client, player);
		if (aim == null) {
			reset();
			return;
		}
		BlockState aimed = aim.ship.storage().stateAt(aim.hit.local());
		if (aimed == null) {
			reset();
			return;
		}
		if (aim.ship.getId() != entityId || !aim.hit.local().equals(local)) {
			entityId = aim.ship.getId();
			local = aim.hit.local().immutable();
			progress = 0.0F;
		}
		state = aimed;
		if (player.getAbilities().instabuild) {
			progress = 1.0F;
		} else {
			BlockPos world = BlockPos.containing(aim.ship.blockCenterWorld(local));
			progress += ShipMining.progressPerTick(
					state.getDestroySpeed(client.level, world),
					player.getDestroySpeed(state),
					player.hasCorrectToolForDrops(state));
			if (progress > 1.0F) {
				progress = 1.0F;
			}
		}
		ClientPlayNetworking.send(new ShipMinePayload(aim.ship.getId(), local));
	}

	private static Aim aim(Minecraft client, LocalPlayer player) {
		Vec3 eye = player.getEyePosition();
		Vec3 end = eye.add(player.getViewVector(1.0F).scale(REACH));
		AABB area = new AABB(eye, end).inflate(1.0);
		Aim best = null;
		for (ShipEntity ship : player.level().getEntitiesOfClass(ShipEntity.class, area)) {
			ShipRaycast.Hit hit = ShipRaycast.clip(ship, eye, end);
			if (hit == null) {
				continue;
			}
			double distanceSqr = eye.distanceToSqr(ship.localToWorld(hit.localHit(), ship.getYRot()));
			if (best == null || distanceSqr < best.distanceSqr) {
				best = new Aim(ship, hit, distanceSqr);
			}
		}
		if (best == null || blocked(client, eye, best.distanceSqr)) {
			return null;
		}
		return best;
	}

	private static boolean blocked(Minecraft client, Vec3 eye, double shipDistanceSqr) {
		HitResult hit = client.hitResult;
		if (hit == null || hit.getType() == HitResult.Type.MISS) {
			return false;
		}
		if (hit instanceof EntityHitResult entityHit && entityHit.getEntity() instanceof ShipEntity) {
			return false;
		}
		return hit.getLocation().distanceToSqr(eye) < shipDistanceSqr - 1.0E-4;
	}

	private record Aim(ShipEntity ship, ShipRaycast.Hit hit, double distanceSqr) {
	}
}
