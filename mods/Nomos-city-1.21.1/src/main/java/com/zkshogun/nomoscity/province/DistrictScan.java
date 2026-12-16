package com.zkshogun.nomoscity.province;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

public final class DistrictScan {
	public record Counts(int miners, int farmers, int lumberjacks, int couriers, int breeders, int fishers, int ships) {
		public int workers() {
			return this.miners + this.farmers + this.lumberjacks + this.couriers + this.breeders + this.fishers;
		}
	}

	private DistrictScan() {
	}

	public static Counts scan(ServerLevel level, BlockPos pos, int radius) {
		boolean workers = FabricLoader.getInstance().isModLoaded("zk-workers");
		boolean ships = FabricLoader.getInstance().isModLoaded("zk-ship");
		if (!workers && !ships) {
			return new Counts(0, 0, 0, 0, 0, 0, 0);
		}
		AABB box = new AABB(pos).inflate(radius);
		int miners = 0;
		int farmers = 0;
		int lumberjacks = 0;
		int couriers = 0;
		int breeders = 0;
		int fishers = 0;
		int shipCount = 0;
		for (Entity entity : level.getEntities((Entity) null, box, entity -> true)) {
			ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
			if (id == null) {
				continue;
			}
			String key = id.toString();
			if (workers) {
				switch (key) {
					case "zk-workers:human_miner" -> miners++;
					case "zk-workers:human_farmer" -> farmers++;
					case "zk-workers:human_lumberjack" -> lumberjacks++;
					case "zk-workers:human_courier" -> couriers++;
					case "zk-workers:human_cow_breeder", "zk-workers:human_chicken_breeder", "zk-workers:human_sheep_breeder", "zk-workers:human_pig_breeder" -> breeders++;
					case "zk-workers:human_fisher" -> fishers++;
					default -> {
					}
				}
			}
			if (ships && "zk-ship:ship".equals(key)) {
				shipCount++;
			}
		}
		return new Counts(miners, farmers, lumberjacks, couriers, breeders, fishers, shipCount);
	}
}
