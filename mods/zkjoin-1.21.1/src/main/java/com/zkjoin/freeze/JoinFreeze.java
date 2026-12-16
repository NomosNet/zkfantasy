package com.zkjoin.freeze;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class JoinFreeze {
	private static final Map<UUID, Pose> FROZEN = new ConcurrentHashMap<>();

	private JoinFreeze() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(JoinFreeze::tick);
		UseBlockCallback.EVENT.register((player, world, hand, hitResult) ->
			denyIfFrozen(player instanceof ServerPlayerEntity serverPlayer ? serverPlayer : null));
		UseItemCallback.EVENT.register((player, world, hand) -> {
			ItemStack stack = player.getStackInHand(hand);
			if (player instanceof ServerPlayerEntity serverPlayer && isFrozen(serverPlayer)) {
				return TypedActionResult.fail(stack);
			}
			return TypedActionResult.pass(stack);
		});
		UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) ->
			denyIfFrozen(player instanceof ServerPlayerEntity serverPlayer ? serverPlayer : null));
		AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) ->
			denyIfFrozen(player instanceof ServerPlayerEntity serverPlayer ? serverPlayer : null));
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) ->
			denyIfFrozen(player instanceof ServerPlayerEntity serverPlayer ? serverPlayer : null));
		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) ->
			!(player instanceof ServerPlayerEntity serverPlayer && isFrozen(serverPlayer)));
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
			!(entity instanceof ServerPlayerEntity serverPlayer && isFrozen(serverPlayer)));
	}

	public static void freeze(ServerPlayerEntity player) {
		FROZEN.put(player.getUuid(), Pose.capture(player));
	}

	public static void unfreeze(ServerPlayerEntity player) {
		FROZEN.remove(player.getUuid());
	}

	public static void remove(UUID playerId) {
		FROZEN.remove(playerId);
	}

	public static boolean isFrozen(ServerPlayerEntity player) {
		return player != null && FROZEN.containsKey(player.getUuid());
	}

	private static ActionResult denyIfFrozen(ServerPlayerEntity player) {
		return isFrozen(player) ? ActionResult.FAIL : ActionResult.PASS;
	}

	private static void tick(MinecraftServer server) {
		for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
			Pose pose = FROZEN.get(player.getUuid());
			if (pose == null) {
				continue;
			}
			player.setVelocity(Vec3d.ZERO);
			player.networkHandler.requestTeleport(pose.x, pose.y, pose.z, pose.yaw, pose.pitch);
		}
	}

	private record Pose(double x, double y, double z, float yaw, float pitch) {
		static Pose capture(ServerPlayerEntity player) {
			return new Pose(player.getX(), player.getY(), player.getZ(), player.getYaw(), player.getPitch());
		}
	}
}
