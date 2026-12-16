package com.zkshogun.nomoscity.compat;

import com.zkshogun.nomoscity.NomosCity;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.UUID;

public final class WorkersCompat {
	private WorkersCompat() {
	}

	public static boolean loaded() {
		return FabricLoader.getInstance().isModLoaded("zk-workers");
	}

	public static @Nullable UUID spawn(ServerLevel level, String entityId, BlockPos origin, int index, String colorId) {
		if (!loaded()) {
			return null;
		}
		ResourceLocation id = ResourceLocation.parse(entityId);
		if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
			NomosCity.LOGGER.warn("Missing worker entity {}", entityId);
			return null;
		}
		EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
		Entity entity = type.create(level);
		if (entity == null) {
			return null;
		}
		double angle = (Math.PI * 2.0 * index) / 8.0;
		double ring = 2.2 + (index / 8) * 1.4;
		double x = origin.getX() + 0.5 + Math.cos(angle) * ring;
		double z = origin.getZ() + 0.5 + Math.sin(angle) * ring;
		double y = origin.getY() + 1.0;
		entity.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
		if (entity instanceof Mob mob) {
			mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(x, y, z)), MobSpawnType.COMMAND, null);
			mob.setPersistenceRequired();
		}
		setColor(entity, colorId);
		level.addFreshEntity(entity);
		return entity.getUUID();
	}

	public static void setColor(Entity entity, String colorId) {
		if (entity == null) {
			return;
		}
		String next = colorId == null ? "" : colorId;
		try {
			Method current = entity.getClass().getMethod("factionColorId");
			Object value = current.invoke(entity);
			if (next.equals(value)) {
				return;
			}
			entity.getClass().getMethod("setFactionColorId", String.class).invoke(entity, next);
		} catch (ReflectiveOperationException exception) {
			NomosCity.LOGGER.warn("Could not set worker faction color");
		}
	}
}
