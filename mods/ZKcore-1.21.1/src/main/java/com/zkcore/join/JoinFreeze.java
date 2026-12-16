package com.zkcore.join;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class JoinFreeze {
	private static final Map<UUID, Pose> FROZEN = new ConcurrentHashMap<>();

	private JoinFreeze() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(JoinFreeze::tick);
		UseBlockCallback.EVENT.register((player, world, hand, hitResult) ->
			denyIfFrozen(player instanceof ServerPlayer serverPlayer ? serverPlayer : null));
		UseItemCallback.EVENT.register((player, world, hand) -> {
			ItemStack stack = player.getItemInHand(hand);
			if (player instanceof ServerPlayer serverPlayer && isFrozen(serverPlayer)) {
				return InteractionResultHolder.fail(stack);
			}
			return InteractionResultHolder.pass(stack);
		});
		UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) ->
			denyIfFrozen(player instanceof ServerPlayer serverPlayer ? serverPlayer : null));
		AttackBlockCallback.EVENT.register((player, world, hand, pos, direction) ->
			denyIfFrozen(player instanceof ServerPlayer serverPlayer ? serverPlayer : null));
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) ->
			denyIfFrozen(player instanceof ServerPlayer serverPlayer ? serverPlayer : null));
		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) ->
			!(player instanceof ServerPlayer serverPlayer && isFrozen(serverPlayer)));
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
			!(entity instanceof ServerPlayer serverPlayer && isFrozen(serverPlayer)));
	}

	public static void freeze(ServerPlayer player) {
		FROZEN.put(player.getUUID(), Pose.capture(player));
	}

	public static void unfreeze(ServerPlayer player) {
		FROZEN.remove(player.getUUID());
	}

	public static void remove(UUID playerId) {
		FROZEN.remove(playerId);
	}

	public static boolean isFrozen(ServerPlayer player) {
		return player != null && FROZEN.containsKey(player.getUUID());
	}

	private static InteractionResult denyIfFrozen(ServerPlayer player) {
		return isFrozen(player) ? InteractionResult.FAIL : InteractionResult.PASS;
	}

	private static void tick(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			Pose pose = FROZEN.get(player.getUUID());
			if (pose == null) {
				continue;
			}
			player.setDeltaMovement(Vec3.ZERO);
			player.connection.teleport(pose.x, pose.y, pose.z, pose.yaw, pose.pitch);
		}
	}

	private record Pose(double x, double y, double z, float yaw, float pitch) {
		static Pose capture(ServerPlayer player) {
			return new Pose(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
		}
	}
}
