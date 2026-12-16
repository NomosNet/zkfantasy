package com.zkshogun.nomoscity.compat;

import com.zkshogun.nomoscity.NomosCity;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.MobSpawnType;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class NomosikiCompat {
	private static boolean resolved;
	private static Method getManager;
	private static Method getPlayerFaction;
	private static Method getFaction;
	private static Method owner;
	private static Method squadGet;
	private static Method formHolding;
	private static Method setOwner;
	private static Method setFollow;
	private static Class<?> nomosikClass;
	private static Method wartimeActive;
	private static Method factionsAtWar;
	private static Method notifyCapture;
	private static Method factionColorId;
	private static Method factionColorRgb;
	private static Method factionDye;
	private static Method factionBanner;

	private NomosikiCompat() {
	}

	public static boolean loaded() {
		return FabricLoader.getInstance().isModLoaded("nomosiki");
	}

	public static @Nullable String playerFaction(MinecraftServer server, UUID playerId) {
		Object manager = manager(server);
		if (manager == null || getPlayerFaction == null) {
			return null;
		}
		try {
			return (String) getPlayerFaction.invoke(manager, playerId);
		} catch (ReflectiveOperationException exception) {
			NomosCity.LOGGER.error("Nomosiki faction lookup failed", exception);
			return null;
		}
	}

	public static boolean isOwner(MinecraftServer server, UUID playerId, String factionName) {
		Object faction = faction(server, factionName);
		if (faction == null || owner == null) {
			return false;
		}
		try {
			return playerId.equals(owner.invoke(faction));
		} catch (ReflectiveOperationException exception) {
			return false;
		}
	}

	public static boolean isWartimeActive(MinecraftServer server) {
		resolve();
		if (wartimeActive == null) {
			return false;
		}
		try {
			return Boolean.TRUE.equals(wartimeActive.invoke(null, server));
		} catch (ReflectiveOperationException exception) {
			return false;
		}
	}

	public static boolean areFactionsAtWar(MinecraftServer server, String factionA, String factionB) {
		resolve();
		if (factionsAtWar == null || factionA == null || factionB == null) {
			return false;
		}
		try {
			return Boolean.TRUE.equals(factionsAtWar.invoke(null, server, factionA, factionB));
		} catch (ReflectiveOperationException exception) {
			return false;
		}
	}

	public static String factionColorId(MinecraftServer server, String factionName) {
		resolve();
		if (factionColorId == null || factionName == null || factionName.isEmpty()) {
			return "";
		}
		try {
			Object value = factionColorId.invoke(null, server, factionName);
			return value instanceof String text ? text : "";
		} catch (ReflectiveOperationException exception) {
			return "";
		}
	}

	public static ItemStack factionDye(MinecraftServer server, String factionName) {
		return factionStack(factionDye, server, factionName);
	}

	public static ItemStack factionBanner(MinecraftServer server, String factionName) {
		return factionStack(factionBanner, server, factionName);
	}

	/** Nametag RGB, or {@code -1} when Nomosiki has no color method or the faction is missing. */
	public static int factionColorRgb(MinecraftServer server, String factionName) {
		resolve();
		if (factionColorRgb == null || factionName == null || factionName.isEmpty()) {
			return -1;
		}
		try {
			Object value = factionColorRgb.invoke(null, server, factionName);
			return value instanceof Integer rgb ? rgb : -1;
		} catch (ReflectiveOperationException exception) {
			return -1;
		}
	}

	public static void notifyCapture(MinecraftServer server, String attacker, String defender, String cityName, boolean started) {
		resolve();
		if (notifyCapture == null) {
			return;
		}
		try {
			notifyCapture.invoke(null, server, attacker, defender, cityName == null ? "" : cityName, started);
		} catch (ReflectiveOperationException exception) {
			NomosCity.LOGGER.warn("Nomosiki capture notice failed", exception);
		}
	}

	public static boolean isMember(MinecraftServer server, UUID playerId, String factionName) {
		if (factionName == null || factionName.isEmpty()) {
			return false;
		}
		String mine = playerFaction(server, playerId);
		return factionName.equals(mine);
	}

	public static @Nullable UUID spawnOwned(ServerLevel level, String entityId, BlockPos origin, int index, UUID ownerId) {
		resolve();
		ResourceLocation id = ResourceLocation.parse(entityId);
		if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
			NomosCity.LOGGER.warn("Missing recruit entity {}", entityId);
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
		stripGear(entity);
		level.addFreshEntity(entity);
		try {
			if (setOwner != null) {
				setOwner.invoke(entity, ownerId);
			}
			if (setFollow != null) {
				setFollow.invoke(entity, false);
			}
		} catch (ReflectiveOperationException exception) {
			NomosCity.LOGGER.error("Could not set recruit owner", exception);
		}
		return entity.getUUID();
	}

	/**
	 * One finished hire becomes a visible squad that holds at the province marker.
	 * The buyer does not have to be online.
	 */
	public static void formHoldingSquad(MinecraftServer server, UUID commanderId, List<UUID> memberIds, BlockPos holdAt, String name) {
		resolve();
		if (squadGet == null || formHolding == null || commanderId == null || memberIds == null || memberIds.isEmpty()) {
			return;
		}
		try {
			Object manager = squadGet.invoke(null, server);
			formHolding.invoke(manager, commanderId, memberIds, holdAt, name);
		} catch (ReflectiveOperationException exception) {
			NomosCity.LOGGER.error("Could not form a garrison squad", exception);
		}
	}

	private static void stripGear(Entity entity) {
		if (!(entity instanceof LivingEntity living)) {
			return;
		}
		for (EquipmentSlot slot : EquipmentSlot.values()) {
			EquipmentSlot.Type type = slot.getType();
			if (type != EquipmentSlot.Type.HAND && type != EquipmentSlot.Type.HUMANOID_ARMOR) {
				continue;
			}
			living.setItemSlot(slot, ItemStack.EMPTY);
			if (living instanceof Mob mob) {
				mob.setDropChance(slot, 0.0F);
			}
		}
	}

	private static ItemStack factionStack(Method method, MinecraftServer server, String factionName) {
		resolve();
		if (method == null || factionName == null || factionName.isEmpty()) {
			return ItemStack.EMPTY;
		}
		try {
			Object value = method.invoke(null, server, factionName);
			return value instanceof ItemStack stack ? stack.copy() : ItemStack.EMPTY;
		} catch (ReflectiveOperationException exception) {
			return ItemStack.EMPTY;
		}
	}

	private static @Nullable Object manager(MinecraftServer server) {
		resolve();
		if (getManager == null) {
			return null;
		}
		try {
			return getManager.invoke(null, server);
		} catch (ReflectiveOperationException exception) {
			return null;
		}
	}

	private static @Nullable Object faction(MinecraftServer server, String factionName) {
		Object manager = manager(server);
		if (manager == null || getFaction == null || factionName == null || factionName.isEmpty()) {
			return null;
		}
		try {
			Object optional = getFaction.invoke(manager, factionName);
			if (optional instanceof Optional<?> present && present.isPresent()) {
				return present.get();
			}
		} catch (ReflectiveOperationException exception) {
			NomosCity.LOGGER.error("Nomosiki faction read failed", exception);
		}
		return null;
	}

	private static void resolve() {
		if (resolved) {
			return;
		}
		resolved = true;
		if (!loaded()) {
			return;
		}
		try {
			Class<?> factionService = Class.forName("com.nomosiki.faction.FactionService");
			getManager = factionService.getMethod("get", MinecraftServer.class);
			Class<?> factionManager = Class.forName("com.nomosiki.faction.FactionManager");
			getPlayerFaction = factionManager.getMethod("getPlayerFaction", UUID.class);
			getFaction = factionManager.getMethod("getFaction", String.class);
			Class<?> factionData = Class.forName("com.nomosiki.faction.FactionData");
			owner = factionData.getMethod("owner");
			Class<?> squadService = Class.forName("com.nomosiki.squad.SquadService");
			squadGet = squadService.getMethod("get", MinecraftServer.class);
			nomosikClass = Class.forName("com.nomosiki.entity.NomosikEntity");
			Class<?> squadManager = Class.forName("com.nomosiki.squad.SquadManager");
			formHolding = squadManager.getMethod("formHoldingSquad", UUID.class, List.class, BlockPos.class, String.class);
			setOwner = nomosikClass.getMethod("setOwnerUUID", UUID.class);
			setFollow = nomosikClass.getMethod("setShouldFollowOwner", boolean.class);
		} catch (ReflectiveOperationException exception) {
			NomosCity.LOGGER.error("Nomosiki compat did not bind", exception);
			getManager = null;
		}
		try {
			Class<?> api = Class.forName("com.nomosiki.api.NomosikiFactionApi");
			wartimeActive = api.getMethod("isWartimeActive", MinecraftServer.class);
			factionsAtWar = api.getMethod("areAtWar", MinecraftServer.class, String.class, String.class);
			notifyCapture = api.getMethod("notifyCapture", MinecraftServer.class, String.class, String.class, String.class, boolean.class);
			factionColorId = api.getMethod("factionColorId", MinecraftServer.class, String.class);
			try {
				factionColorRgb = api.getMethod("factionColorRgb", MinecraftServer.class, String.class);
			} catch (ReflectiveOperationException exception) {
				factionColorRgb = null;
			}
			try {
				factionDye = api.getMethod("factionDye", MinecraftServer.class, String.class);
			} catch (ReflectiveOperationException exception) {
				factionDye = null;
			}
			try {
				factionBanner = api.getMethod("factionBanner", MinecraftServer.class, String.class);
			} catch (ReflectiveOperationException exception) {
				factionBanner = null;
			}
		} catch (ReflectiveOperationException exception) {
			NomosCity.LOGGER.warn("Nomosiki wartime API is missing; city capture stays closed");
			wartimeActive = null;
			factionsAtWar = null;
			notifyCapture = null;
			factionColorRgb = null;
		}
	}
}
