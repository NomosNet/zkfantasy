package com.zkshogun.nomoscity.province;

import com.zkshogun.nomoscity.compat.NomosikiCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class ProvinceProtection {
	public enum Action {
		BREAK("сломать"),
		PLACE("поставить"),
		USE("использовать");

		private final String label;

		Action(String label) {
			this.label = label;
		}

		public String label() {
			return this.label;
		}
	}

	private ProvinceProtection() {
	}

	/** @return {@code true} when the action must be cancelled, with a silent moderation report */
	public static boolean blocked(ServerPlayer player, BlockPos pos, Action action, BlockState state) {
		Province province = denied(player, pos);
		if (province == null) {
			return false;
		}
		ProvinceModeration.report(player, pos, action, state, province);
		return true;
	}

	private static @Nullable Province denied(ServerPlayer player, BlockPos pos) {
		if (player.hasPermissions(2)) {
			return null;
		}
		MinecraftServer server = player.server;
		if (NomosikiCompat.isWartimeActive(server)) {
			return null;
		}
		String dimension = player.serverLevel().dimension().location().toString();
		for (Province province : ProvinceSavedData.get(server).all()) {
			if (!contains(province, dimension, pos)) {
				continue;
			}
			if (!NomosikiCompat.isMember(server, player.getUUID(), province.faction())) {
				return province;
			}
		}
		return null;
	}

	private static boolean contains(Province province, String dimension, BlockPos pos) {
		if (!province.claimed() || !province.dimension().equals(dimension)) {
			return false;
		}
		int radius = province.radius();
		int dx = Math.abs(pos.getX() - province.pos().getX());
		int dz = Math.abs(pos.getZ() - province.pos().getZ());
		if (dx <= radius && dz <= radius) {
			return true;
		}
		return province.hasChunk(ClaimChunks.key(pos.getX() >> 4, pos.getZ() >> 4));
	}
}
