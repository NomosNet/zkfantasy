package com.zkshogun.nomoscity.province;

import com.zkshogun.nomoscity.compat.BlueMapCompat;
import com.zkshogun.nomoscity.compat.NomosikiCompat;
import com.zkshogun.nomoscity.compat.WorkersCompat;
import com.zkshogun.nomoscity.config.CityConfig;
import com.zkshogun.nomoscity.network.ProvinceLabelsPayload;
import com.zkshogun.nomoscity.network.ProvinceListPayload;
import com.zkshogun.nomoscity.network.ProvinceScreenPayload;
import com.zkshogun.nomoscity.registry.ModBlocks;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ProvinceService {
	private static final double ACTION_RANGE_SQR = 32.0 * 32.0;
	private static final Map<UUID, Capture> CAPTURES = new HashMap<>();
	private static final Set<UUID> LEVEL_SENDING = new HashSet<>();
	private static final Set<UUID> RELIGION_SENDING = new HashSet<>();

	private ProvinceService() {
	}

	public static void tick(MinecraftServer server) {
		if (server.getTickCount() % 20 != 0) {
			return;
		}
		tickCaptures(server);
		ProvinceSavedData data = ProvinceSavedData.get(server);
		boolean dirty = false;
		for (Province province : data.all()) {
			if (finishReady(server, province, province.orders(), false)) {
				dirty = true;
			}
			if (finishReady(server, province, province.workerOrders(), true)) {
				dirty = true;
			}
			if (recolorWorkers(server, province)) {
				dirty = true;
			}
		}
		if (dirty) {
			data.setDirty();
		}
		pushLabels(server);
	}

	public static void onPlaced(ServerLevel level, BlockPos pos) {
		getOrCreate(level, pos);
	}

	public static void open(ServerPlayer player, BlockPos pos) {
		if (!player.serverLevel().getBlockState(pos).is(ModBlocks.PROVINCE_MARKER)) {
			return;
		}
		Province province = getOrCreate(player.serverLevel(), pos);
		if (!near(player, province)) {
			tell(player, "message.nomos-city.too_far");
			return;
		}
		ServerPlayNetworking.send(player, screenPayload(player, province));
	}

	public static void openList(ServerPlayer player) {
		ServerPlayNetworking.send(player, listPayload(player.server));
	}

	public static void register(ServerPlayer player, BlockPos pos, String rawName) {
		Province province = requireNear(player, pos);
		if (province == null) {
			return;
		}
		if (!NomosikiCompat.loaded()) {
			tell(player, "message.nomos-city.need_nomosiki");
			return;
		}
		if (province.claimed()) {
			tell(player, "message.nomos-city.already_claimed");
			return;
		}
		String faction = NomosikiCompat.playerFaction(player.server, player.getUUID());
		if (faction == null || faction.isEmpty()) {
			tell(player, "message.nomos-city.need_faction");
			return;
		}
		if (!NomosikiCompat.isOwner(player.server, player.getUUID(), faction)) {
			tell(player, "message.nomos-city.not_leader");
			return;
		}
		String name = cleanName(rawName);
		if (!validName(name)) {
			tell(player, "message.nomos-city.bad_name");
			return;
		}
		ProvinceSavedData data = ProvinceSavedData.get(player.server);
		if (data.nameTaken(name, province)) {
			tell(player, "message.nomos-city.name_taken");
			return;
		}
		province.name(name);
		province.faction(faction);
		data.setDirty();
		BlueMapCompat.refresh(player.server);
		tell(player, "message.nomos-city.registered", name, faction);
		open(player, pos);
	}

	public static void cycleReligion(ServerPlayer player, BlockPos pos) {
		Province province = requireNear(player, pos);
		if (province == null) {
			return;
		}
		boolean admin = player.hasPermissions(2);
		if (!admin) {
			tell(player, "message.nomos-city.religion_admin");
			return;
		}
		ProvinceReligion next = province.religion().next();
		if (next != province.religion()) {
			province.clearReligionRequest();
		}
		province.religion(next);
		ProvinceSavedData.get(player.server).setDirty();
		BlueMapCompat.refresh(player.server);
		tell(player, "message.nomos-city.religion_set", Component.translatable(province.religion().translationKey()));
		open(player, pos);
	}

	public static void requestLevel(ServerPlayer player, BlockPos pos) {
		Province province = requireNear(player, pos);
		if (province == null || !memberRequester(player, province)) {
			return;
		}
		if (province.level() >= 5) {
			return;
		}
		if (province.levelRequestPending()) {
			tell(player, "message.nomos-city.request_pending");
			return;
		}
		String url = CityConfig.get().requestWebhookUrl;
		if (url == null || url.isBlank()) {
			tell(player, "message.nomos-city.request_unavailable");
			return;
		}
		if (!LEVEL_SENDING.add(province.id())) {
			return;
		}
		int levelAtRequest = province.level();
		MinecraftServer server = player.server;
		UUID playerId = player.getUUID();
		UUID provinceId = province.id();
		ProvinceRequests.post(url, ProvinceRequests.levelEmbed(player, province), success -> server.execute(() ->
			finishLevelRequest(server, playerId, provinceId, levelAtRequest, success)));
	}

	public static void requestReligion(ServerPlayer player, BlockPos pos, String religionId) {
		Province province = requireNear(player, pos);
		if (province == null || !memberRequester(player, province)) {
			return;
		}
		if (province.level() < 3) {
			return;
		}
		ProvinceReligion target = ProvinceReligion.parse(religionId);
		if (target == null || target == province.religion()) {
			return;
		}
		if (province.religionRequestPending()) {
			tell(player, "message.nomos-city.request_pending");
			return;
		}
		String url = CityConfig.get().requestWebhookUrl;
		if (url == null || url.isBlank()) {
			tell(player, "message.nomos-city.request_unavailable");
			return;
		}
		if (!RELIGION_SENDING.add(province.id())) {
			return;
		}
		String religionAtRequest = province.religion().id();
		MinecraftServer server = player.server;
		UUID playerId = player.getUUID();
		UUID provinceId = province.id();
		ProvinceRequests.post(url, ProvinceRequests.religionEmbed(player, province, target), success -> server.execute(() ->
			finishReligionRequest(server, playerId, provinceId, religionAtRequest, success)));
	}

	private static boolean memberRequester(ServerPlayer player, Province province) {
		if (player.hasPermissions(2)) {
			return false;
		}
		if (!province.claimed() || !NomosikiCompat.isMember(player.server, player.getUUID(), province.faction())) {
			tell(player, "message.nomos-city.request_member");
			return false;
		}
		return true;
	}

	private static void finishLevelRequest(MinecraftServer server, UUID playerId, UUID provinceId, int levelAtRequest, boolean success) {
		LEVEL_SENDING.remove(provinceId);
		Province province = findProvince(server, provinceId);
		ServerPlayer player = server.getPlayerList().getPlayer(playerId);
		if (!success) {
			if (player != null) {
				tell(player, "message.nomos-city.request_failed");
			}
			return;
		}
		if (province != null && province.level() == levelAtRequest) {
			province.levelRequest(levelAtRequest);
			ProvinceSavedData.get(server).setDirty();
		}
		if (player != null) {
			tell(player, "message.nomos-city.request_sent");
			if (province != null && near(player, province)) {
				open(player, province.pos());
			}
		}
	}

	private static void finishReligionRequest(MinecraftServer server, UUID playerId, UUID provinceId, String religionAtRequest, boolean success) {
		RELIGION_SENDING.remove(provinceId);
		Province province = findProvince(server, provinceId);
		ServerPlayer player = server.getPlayerList().getPlayer(playerId);
		if (!success) {
			if (player != null) {
				tell(player, "message.nomos-city.request_failed");
			}
			return;
		}
		if (province != null && province.religion().id().equals(religionAtRequest)) {
			province.religionRequest(religionAtRequest);
			ProvinceSavedData.get(server).setDirty();
		}
		if (player != null) {
			tell(player, "message.nomos-city.request_sent");
			if (province != null && near(player, province)) {
				open(player, province.pos());
			}
		}
	}

	public static void setLevel(ServerPlayer player, Province province, int level) {
		if (!player.hasPermissions(2)) {
			return;
		}
		int next = Mth.clamp(level, 0, 5);
		if (next != province.level()) {
			province.clearLevelRequest();
		}
		province.level(next);
		ProvinceSavedData.get(player.server).setDirty();
		BlueMapCompat.refresh(player.server);
		tell(player, "message.nomos-city.set_level", displayName(province), Component.translatable(levelKey(province.level())));
	}

	public static void setRadius(ServerPlayer player, Province province, int radius) {
		if (!player.hasPermissions(2)) {
			return;
		}
		province.radius(Mth.clamp(radius, 8, 256));
		ProvinceSavedData.get(player.server).setDirty();
		BlueMapCompat.refresh(player.server);
		tell(player, "message.nomos-city.set_radius", displayName(province), province.radius());
	}

	public static void unclaim(ServerPlayer player, Province province) {
		if (!player.hasPermissions(2)) {
			return;
		}
		province.faction("");
		province.name("");
		province.clearChunks();
		province.clearLevelRequest();
		province.clearReligionRequest();
		province.orders().clear();
		province.workerOrders().clear();
		province.garrison().clear();
		ProvinceSavedData.get(player.server).setDirty();
		BlueMapCompat.refresh(player.server);
		tell(player, "message.nomos-city.unclaimed");
	}

	public static void rename(ServerPlayer player, Province province, String rawName) {
		if (!player.hasPermissions(2)) {
			return;
		}
		String name = cleanName(rawName);
		if (!validName(name)) {
			tell(player, "message.nomos-city.bad_name");
			return;
		}
		ProvinceSavedData data = ProvinceSavedData.get(player.server);
		if (data.nameTaken(name, province)) {
			tell(player, "message.nomos-city.name_taken");
			return;
		}
		province.name(name);
		data.setDirty();
		BlueMapCompat.refresh(player.server);
		tell(player, "message.nomos-city.renamed", name);
	}

	public static @Nullable Province byName(MinecraftServer server, String name) {
		return ProvinceSavedData.get(server).findByName(name);
	}

	public static @Nullable Province lookedAt(ServerPlayer player) {
		HitResult hit = player.pick(6.0, 1.0F, false);
		if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
			return null;
		}
		BlockPos pos = blockHit.getBlockPos();
		if (!player.serverLevel().getBlockState(pos).is(ModBlocks.PROVINCE_MARKER)) {
			return null;
		}
		return getOrCreate(player.serverLevel(), pos);
	}

	public static void hire(ServerPlayer player, BlockPos pos, String typeId, int count) {
		Province province = requireNear(player, pos);
		if (province == null) {
			return;
		}
		if (!NomosikiCompat.loaded()) {
			tell(player, "message.nomos-city.need_nomosiki");
			return;
		}
		if (!province.claimed() || !NomosikiCompat.isMember(player.server, player.getUUID(), province.faction())) {
			tell(player, "message.nomos-city.not_member");
			return;
		}
		if (province.level() <= 0) {
			tell(player, "message.nomos-city.level_unset");
			return;
		}
		RecruitType type = RecruitType.byId(typeId);
		if (type == null || !type.unlockedAt(province.level(), province.religion())) {
			if (type != null && province.level() >= type.minLevel() && type.requiredReligion() != null) {
				tell(player, "message.nomos-city.recruit_religion", Component.translatable(type.requiredReligion().translationKey()));
			} else {
				tell(player, "message.nomos-city.recruit_locked");
			}
			return;
		}
		int slots = queueLeft(province.level(), CityConfig.get().unitsPerLevel, province.pendingCount());
		if (count < 1 || count > slots) {
			tell(player, "message.nomos-city.bad_count", Math.max(slots, 0));
			return;
		}
		CityConfig config = CityConfig.get();
		int coins = type.coinCost() * count;
		float food = type.value() * count * config.saturationPerValue;
		if (!canPay(player, province, coins, food, config)) {
			return;
		}
		long baseTicks = (long) type.value() * count * config.secondsPerValue * 20L;
		long now = player.server.overworld().getGameTime();
		province.orders().add(new RecruitOrder(
			UUID.randomUUID(),
			type.id(),
			count,
			player.getUUID(),
			player.getGameProfile().getName(),
			baseTicks,
			now + baseTicks
		));
		ProvinceSavedData.get(player.server).setDirty();
		tell(player, "message.nomos-city.order_placed", count, Component.translatable(type.translationKey()), config.secondsPerValue * type.value() * count);
		open(player, pos);
	}

	public static void hireWorker(ServerPlayer player, BlockPos pos, String typeId, int count) {
		Province province = requireMember(player, pos);
		if (province == null) {
			return;
		}
		if (!WorkersCompat.loaded()) {
			tell(player, "message.nomos-city.need_workers");
			return;
		}
		if (province.level() <= 0) {
			tell(player, "message.nomos-city.level_unset");
			return;
		}
		WorkerRecruit type = WorkerRecruit.byId(typeId);
		if (type == null) {
			tell(player, "message.nomos-city.not_found");
			return;
		}
		int slots = queueLeft(province.level(), CityConfig.get().workersPerLevel, province.pendingWorkerCount());
		if (count < 1 || count > slots) {
			tell(player, "message.nomos-city.bad_count", Math.max(slots, 0));
			return;
		}
		CityConfig config = CityConfig.get();
		int coins = type.coinCost() * count;
		float food = type.value() * count * config.saturationPerValue;
		if (!canPay(player, province, coins, food, config)) {
			return;
		}
		long baseTicks = (long) type.value() * count * config.secondsPerValue * 20L;
		long now = player.server.overworld().getGameTime();
		province.workerOrders().add(new RecruitOrder(
			UUID.randomUUID(),
			type.id(),
			count,
			player.getUUID(),
			player.getGameProfile().getName(),
			baseTicks,
			now + baseTicks
		));
		ProvinceSavedData.get(player.server).setDirty();
		tell(player, "message.nomos-city.order_placed", count, Component.translatable(type.translationKey()), config.secondsPerValue * type.value() * count);
		open(player, pos);
	}

	public static void buySupply(ServerPlayer player, BlockPos pos, String offerId, int count) {
		Province province = requireMember(player, pos);
		if (province == null) {
			return;
		}
		if (!WorkersCompat.loaded()) {
			tell(player, "message.nomos-city.need_workers");
			return;
		}
		SupplyOffer offer = SupplyOffer.byId(offerId);
		if (offer == null || count < 1 || count > 64) {
			tell(player, "message.nomos-city.bad_count", 64);
			return;
		}
		ResourceLocation id = ResourceLocation.parse(offer.itemId());
		if (!BuiltInRegistries.ITEM.containsKey(id)) {
			tell(player, "message.nomos-city.order_failed");
			return;
		}
		Item item = BuiltInRegistries.ITEM.get(id);
		if (item == Items.AIR) {
			tell(player, "message.nomos-city.order_failed");
			return;
		}
		int coins = offer.coinCost() * count;
		if (Payments.countCopper(player.getInventory()) < coins || !Payments.takeCoins(player, coins)) {
			tell(player, "message.nomos-city.not_enough_coins", coins);
			return;
		}
		ItemStack stack = new ItemStack(item, count);
		player.getInventory().add(stack);
		if (!stack.isEmpty()) {
			player.drop(stack, false);
		}
		tell(player, "message.nomos-city.bought", count, Component.translatable(offer.translationKey()));
		open(player, pos);
	}

	public static void buyResource(ServerPlayer player, BlockPos pos, String offerId, int count) {
		Province province = requireMember(player, pos);
		if (province == null) {
			return;
		}
		ResourceOffer offer = ResourceOffer.byId(offerId);
		if (offer == null || count < 1 || count > 64) {
			tell(player, "message.nomos-city.bad_count", 64);
			return;
		}
		Item item = offer.item();
		if (item == null) {
			tell(player, "message.nomos-city.order_failed");
			return;
		}
		int coins = offer.coinCost() * count;
		if (Payments.countCopper(player.getInventory()) < coins || !Payments.takeCoins(player, coins)) {
			tell(player, "message.nomos-city.not_enough_coins", coins);
			return;
		}
		int left = count;
		int max = Math.max(1, new ItemStack(item).getMaxStackSize());
		while (left > 0) {
			int give = Math.min(left, max);
			ItemStack stack = new ItemStack(item, give);
			player.getInventory().add(stack);
			if (!stack.isEmpty()) {
				player.drop(stack, false);
			}
			left -= give;
		}
		tell(player, "message.nomos-city.bought", count, Component.translatable(offer.translationKey()));
		open(player, pos);
	}

	public static void buyFactionDye(ServerPlayer player, BlockPos pos, int bundles) {
		buyFactionGoods(player, pos, bundles, true);
	}

	public static void buyFactionBanner(ServerPlayer player, BlockPos pos, int bundles) {
		buyFactionGoods(player, pos, bundles, false);
	}

	private static void buyFactionGoods(ServerPlayer player, BlockPos pos, int bundles, boolean dye) {
		Province province = requireMember(player, pos);
		if (province == null) {
			return;
		}
		if (bundles < 1 || bundles > 64) {
			tell(player, "message.nomos-city.bad_count", 64);
			return;
		}
		ItemStack template = dye
			? NomosikiCompat.factionDye(player.server, province.faction())
			: NomosikiCompat.factionBanner(player.server, province.faction());
		if (template.isEmpty()) {
			tell(player, "message.nomos-city.order_failed");
			return;
		}
		int coins = (dye ? 5 : 1) * bundles;
		if (Payments.countCopper(player.getInventory()) < coins || !Payments.takeCoins(player, coins)) {
			tell(player, "message.nomos-city.not_enough_coins", coins);
			return;
		}
		int total = (dye ? 64 : 16) * bundles;
		giveCopies(player, template, total);
		tell(player, "message.nomos-city.bought", total, template.getHoverName());
		open(player, pos);
	}

	private static void giveCopies(ServerPlayer player, ItemStack template, int total) {
		int left = total;
		int max = Math.max(1, template.getMaxStackSize());
		while (left > 0) {
			int give = Math.min(left, max);
			ItemStack stack = template.copyWithCount(give);
			player.getInventory().add(stack);
			if (!stack.isEmpty()) {
				player.drop(stack, false);
			}
			left -= give;
		}
	}

	public static void rush(ServerPlayer player, BlockPos pos, String orderId, boolean food) {
		Province province = requireNear(player, pos);
		if (province == null) {
			return;
		}
		if (!province.claimed() || !NomosikiCompat.isMember(player.server, player.getUUID(), province.faction())) {
			tell(player, "message.nomos-city.not_member");
			return;
		}
		RecruitOrder order = findOrder(province, orderId);
		if (order == null) {
			tell(player, "message.nomos-city.not_found");
			return;
		}
		CityConfig config = CityConfig.get();
		long now = player.server.overworld().getGameTime();
		long remaining = order.readyAt() - now;
		long floor = Math.max(20L, (long) Math.ceil(order.baseTicks() * config.minDurationFraction));
		if (remaining <= floor) {
			tell(player, "message.nomos-city.rush_floor");
			return;
		}
		long reduction;
		if (food) {
			float taken = Payments.takeOneFood(province.granary(), config.minFoodSaturation);
			if (taken <= 0.0F) {
				taken = Payments.takeOneFood(player.getInventory(), config.minFoodSaturation);
			}
			if (taken <= 0.0F) {
				tell(player, "message.nomos-city.no_food_extra");
				return;
			}
			reduction = (long) ((taken / config.rushSaturationChunk) * config.secondsPerValue * 20.0F);
		} else {
			if (!Payments.removeEmeralds(player.getInventory(), 1)) {
				tell(player, "message.nomos-city.no_emerald_extra");
				return;
			}
			reduction = config.secondsPerValue * 20L;
		}
		if (reduction < 1L) {
			reduction = 1L;
		}
		long next = Math.max(floor, remaining - reduction);
		order.readyAt(now + next);
		ProvinceSavedData.get(player.server).setDirty();
		tell(player, "message.nomos-city.order_rushed", (int) (next / 20L));
		open(player, pos);
	}

	public static void granaryClick(ServerPlayer player, BlockPos pos, String area, int packed) {
		Province province = requireMember(player, pos);
		if (province == null) {
			return;
		}
		boolean granary = "g".equals(area);
		int slot = packed & 0xFF;
		int button = (packed >> 8) & 0xFF;
		boolean shift = ((packed >> 16) & 1) != 0;
		if (granary) {
			if (!granarySlot(slot)) {
				return;
			}
		} else if (!"p".equals(area) || slot < 0 || slot > 35) {
			return;
		}
		float minimum = CityConfig.get().minFoodSaturation;
		boolean changed = shift
			? (granary ? moveGranaryToInventory(player, province, slot) : moveInventoryToGranary(player, province, slot, minimum))
			: (button == 0 || button == 1) && clickGranarySlot(player, province, granary, slot, button == 1, minimum);
		if (!changed) {
			return;
		}
		ProvinceSavedData.get(player.server).setDirty();
		player.containerMenu.broadcastChanges();
		open(player, pos);
	}

	private static boolean moveGranaryToInventory(ServerPlayer player, Province province, int slot) {
		ItemStack stack = province.granary().get(slot);
		if (stack.isEmpty()) {
			return false;
		}
		int before = stack.getCount();
		ItemStack moving = stack.copy();
		province.granary().set(slot, ItemStack.EMPTY);
		player.getInventory().add(moving);
		if (!moving.isEmpty()) {
			province.granary().set(slot, moving);
		}
		return moving.getCount() != before;
	}

	private static boolean moveInventoryToGranary(ServerPlayer player, Province province, int slot, float minimum) {
		ItemStack stack = player.getInventory().getItem(slot);
		if (stack.isEmpty()) {
			return false;
		}
		if (!Payments.acceptable(stack, minimum)) {
			tell(player, "message.nomos-city.food_rejected");
			return false;
		}
		int left = stack.getCount();
		for (ItemStack slotStack : province.granary()) {
			if (left <= 0 || slotStack.isEmpty() || !ItemStack.isSameItemSameComponents(slotStack, stack)) {
				continue;
			}
			int move = Math.min(slotStack.getMaxStackSize() - slotStack.getCount(), left);
			if (move <= 0) {
				continue;
			}
			slotStack.grow(move);
			left -= move;
		}
		for (int i = 0; i < Province.GRANARY_SLOTS && left > 0; i++) {
			if (!province.granary().get(i).isEmpty()) {
				continue;
			}
			int move = Math.min(stack.getMaxStackSize(), left);
			ItemStack placed = stack.copy();
			placed.setCount(move);
			province.granary().set(i, placed);
			left -= move;
		}
		int moved = stack.getCount() - left;
		if (moved <= 0) {
			return false;
		}
		stack.shrink(moved);
		if (stack.isEmpty()) {
			player.getInventory().setItem(slot, ItemStack.EMPTY);
		}
		return true;
	}

	private static boolean clickGranarySlot(ServerPlayer player, Province province, boolean granary, int slot, boolean single, float minimum) {
		ItemStack carried = player.containerMenu.getCarried();
		ItemStack current = granary ? province.granary().get(slot) : player.getInventory().getItem(slot);
		if (carried.isEmpty()) {
			if (current.isEmpty()) {
				return false;
			}
			int take = single ? (current.getCount() + 1) / 2 : current.getCount();
			ItemStack picked = current.copy();
			picked.setCount(take);
			current.shrink(take);
			setGranaryStack(player, province, granary, slot, current.isEmpty() ? ItemStack.EMPTY : current);
			player.containerMenu.setCarried(picked);
			return true;
		}
		if (granary && !Payments.acceptable(carried, minimum)) {
			tell(player, "message.nomos-city.food_rejected");
			return false;
		}
		if (current.isEmpty()) {
			int place = single ? 1 : carried.getCount();
			place = Math.min(place, carried.getMaxStackSize());
			ItemStack placed = carried.copy();
			placed.setCount(place);
			setGranaryStack(player, province, granary, slot, placed);
			carried.shrink(place);
			player.containerMenu.setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
			return true;
		}
		if (ItemStack.isSameItemSameComponents(current, carried)) {
			int move = Math.min(current.getMaxStackSize() - current.getCount(), single ? 1 : carried.getCount());
			if (move <= 0) {
				return false;
			}
			current.grow(move);
			carried.shrink(move);
			player.containerMenu.setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
			return true;
		}
		if (single) {
			return false;
		}
		ItemStack placed = carried.copy();
		ItemStack picked = current.copy();
		setGranaryStack(player, province, granary, slot, placed);
		player.containerMenu.setCarried(picked);
		return true;
	}

	private static void setGranaryStack(ServerPlayer player, Province province, boolean granary, int slot, ItemStack stack) {
		if (granary) {
			province.granary().set(slot, stack);
		} else {
			player.getInventory().setItem(slot, stack);
		}
	}

	public static void adjustLevel(ServerPlayer player, BlockPos pos, int delta) {
		Province province = requireNear(player, pos);
		if (province == null || !player.hasPermissions(2)) {
			return;
		}
		setLevel(player, province, province.level() + delta);
		open(player, pos);
	}

	public static void adjustRadius(ServerPlayer player, BlockPos pos, int delta) {
		Province province = requireNear(player, pos);
		if (province == null || !player.hasPermissions(2)) {
			return;
		}
		setRadius(player, province, province.radius() + delta);
		open(player, pos);
	}

	private static boolean canPay(ServerPlayer player, Province province, int coins, float food, CityConfig config) {
		if (Payments.countCopper(player.getInventory()) < coins) {
			tell(player, "message.nomos-city.not_enough_coins", coins);
			return false;
		}
		float granaryFood = Payments.availableFood(province.granary(), config.minFoodSaturation);
		float inventoryFood = Payments.availableFood(player.getInventory(), config.minFoodSaturation);
		if (granaryFood + inventoryFood + 0.001F < food) {
			tell(player, "message.nomos-city.not_enough_food", Math.round(food));
			return false;
		}
		if (!Payments.takeCoins(player, coins)) {
			tell(player, "message.nomos-city.not_enough_coins", coins);
			return false;
		}
		float left = food - Payments.consumeFood(province.granary(), food, config.minFoodSaturation);
		if (left > 0.001F && !Payments.takeFood(player.getInventory(), left, config.minFoodSaturation)) {
			tell(player, "message.nomos-city.not_enough_food", Math.round(food));
			return false;
		}
		return true;
	}

	private static boolean finishReady(MinecraftServer server, Province province, List<RecruitOrder> orders, boolean workers) {
		long now = server.overworld().getGameTime();
		boolean dirty = false;
		Iterator<RecruitOrder> iterator = orders.iterator();
		while (iterator.hasNext()) {
			RecruitOrder order = iterator.next();
			if (order.readyAt() > now) {
				continue;
			}
			iterator.remove();
			dirty = true;
			if (workers) {
				finishWorkerOrder(server, province, order);
			} else {
				finishOrder(server, province, order);
			}
		}
		return dirty;
	}

	private static void finishOrder(MinecraftServer server, Province province, RecruitOrder order) {
		RecruitType type = RecruitType.byId(order.typeId());
		ServerLevel level = dimension(server, province.dimension());
		ServerPlayer buyer = server.getPlayerList().getPlayer(order.buyer());
		int spawned = 0;
		List<UUID> enlisted = new ArrayList<>();
		if (type != null && level != null) {
			for (int i = 0; i < order.count(); i++) {
				UUID id = NomosikiCompat.spawnOwned(level, type.entityId(), province.pos(), province.garrison().size() + i, order.buyer());
				if (id != null) {
					province.garrison().add(id);
					enlisted.add(id);
					spawned++;
				}
			}
			if (!enlisted.isEmpty()) {
				NomosikiCompat.formHoldingSquad(server, order.buyer(), enlisted, province.pos(), type.translationKey());
			}
		}
		if (buyer != null) {
			if (type != null && spawned > 0) {
				buyer.sendSystemMessage(Component.translatable("message.nomos-city.order_ready", spawned, Component.translatable(type.translationKey())));
			} else {
				buyer.sendSystemMessage(Component.translatable("message.nomos-city.order_failed"));
			}
		}
	}

	private static void finishWorkerOrder(MinecraftServer server, Province province, RecruitOrder order) {
		WorkerRecruit type = WorkerRecruit.byId(order.typeId());
		ServerLevel level = dimension(server, province.dimension());
		ServerPlayer buyer = server.getPlayerList().getPlayer(order.buyer());
		int spawned = 0;
		String color = NomosikiCompat.factionColorId(server, province.faction());
		if (type != null && level != null) {
			for (int i = 0; i < order.count(); i++) {
				UUID id = WorkersCompat.spawn(level, type.entityId(), province.pos(), province.workers().size() + i, color);
				if (id != null) {
					province.workers().add(id);
					spawned++;
				}
			}
		}
		if (buyer != null) {
			if (type != null && spawned > 0) {
				buyer.sendSystemMessage(Component.translatable("message.nomos-city.worker_ready", spawned, Component.translatable(type.translationKey())));
			} else {
				buyer.sendSystemMessage(Component.translatable("message.nomos-city.order_failed"));
			}
		}
	}

	private static boolean recolorWorkers(MinecraftServer server, Province province) {
		if (province.workers().isEmpty()) {
			return false;
		}
		String color = province.claimed() ? NomosikiCompat.factionColorId(server, province.faction()) : "";
		boolean dirty = false;
		Iterator<UUID> ids = province.workers().iterator();
		while (ids.hasNext()) {
			UUID id = ids.next();
			Entity entity = findLoaded(server, id);
			if (entity == null) {
				continue;
			}
			if (!entity.isAlive() || entity.isRemoved()) {
				ids.remove();
				dirty = true;
				continue;
			}
			WorkersCompat.setColor(entity, color);
		}
		return dirty;
	}

	private static int queueLeft(int level, int perLevel, int pending) {
		int cap = Math.max(0, level) * perLevel;
		return cap - pending;
	}

	private static Province getOrCreate(ServerLevel level, BlockPos pos) {
		ProvinceSavedData data = ProvinceSavedData.get(level.getServer());
		String dimension = level.dimension().location().toString();
		Province existing = data.find(dimension, pos);
		if (existing != null) {
			return existing;
		}
		Province created = new Province(UUID.randomUUID(), dimension, pos, CityConfig.get().defaultRadius);
		data.add(created);
		BlueMapCompat.refresh(level.getServer());
		return created;
	}

	private static @Nullable Province requireNear(ServerPlayer player, BlockPos pos) {
		if (!player.serverLevel().getBlockState(pos).is(ModBlocks.PROVINCE_MARKER)) {
			tell(player, "message.nomos-city.not_found");
			return null;
		}
		Province province = getOrCreate(player.serverLevel(), pos);
		if (!near(player, province)) {
			tell(player, "message.nomos-city.too_far");
			return null;
		}
		return province;
	}

	private static boolean near(ServerPlayer player, Province province) {
		if (!player.serverLevel().dimension().location().toString().equals(province.dimension())) {
			return false;
		}
		return player.distanceToSqr(province.pos().getX() + 0.5, province.pos().getY() + 0.5, province.pos().getZ() + 0.5) <= ACTION_RANGE_SQR;
	}

	private static @Nullable Province requireMember(ServerPlayer player, BlockPos pos) {
		Province province = requireNear(player, pos);
		if (province == null) {
			return null;
		}
		if (!province.claimed() || !NomosikiCompat.isMember(player.server, player.getUUID(), province.faction())) {
			tell(player, "message.nomos-city.not_member");
			return null;
		}
		return province;
	}

	private static boolean granarySlot(int slot) {
		return slot >= 0 && slot < Province.GRANARY_SLOTS;
	}

	private static void pushLabels(MinecraftServer server) {
		ProvinceSavedData data = ProvinceSavedData.get(server);
		long now = server.overworld().getGameTime();
		double range = 48.0 * 48.0;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			String dimension = player.serverLevel().dimension().location().toString();
			List<ProvinceLabelsPayload.Label> labels = new ArrayList<>();
			for (Province province : data.all()) {
				if (!province.dimension().equals(dimension)) {
					continue;
				}
				if (player.distanceToSqr(province.pos().getX() + 0.5, province.pos().getY() + 0.5, province.pos().getZ() + 0.5) > range) {
					continue;
				}
				int shortest = -1;
				for (RecruitOrder order : province.orders()) {
					int seconds = (int) Math.max(0L, (order.readyAt() - now) / 20L);
					if (shortest < 0 || seconds < shortest) {
						shortest = seconds;
					}
				}
				int cap = Math.max(0, province.level()) * CityConfig.get().unitsPerLevel;
				labels.add(new ProvinceLabelsPayload.Label(
					province.pos(),
					province.name(),
					province.faction(),
					province.level(),
					province.religion().id(),
					livingGarrison(server, province),
					cap,
					shortest
				));
			}
			ServerPlayNetworking.send(player, new ProvinceLabelsPayload(dimension, labels));
		}
	}

	private static int livingGarrison(MinecraftServer server, Province province) {
		boolean dirty = false;
		int living = 0;
		Iterator<UUID> soldiers = province.garrison().iterator();
		while (soldiers.hasNext()) {
			UUID id = soldiers.next();
			Entity entity = findLoaded(server, id);
			if (entity == null) {
				living++;
				continue;
			}
			if (!entity.isAlive() || entity.isRemoved()) {
				soldiers.remove();
				dirty = true;
				continue;
			}
			living++;
		}
		if (dirty) {
			ProvinceSavedData.get(server).setDirty();
		}
		return living;
	}

	private static @Nullable Entity findLoaded(MinecraftServer server, UUID id) {
		for (ServerLevel level : server.getAllLevels()) {
			Entity entity = level.getEntity(id);
			if (entity != null) {
				return entity;
			}
		}
		return null;
	}

	private static @Nullable RecruitOrder findOrder(Province province, String orderId) {
		RecruitOrder soldier = findOrder(province.orders(), orderId);
		return soldier != null ? soldier : findOrder(province.workerOrders(), orderId);
	}

	private static @Nullable RecruitOrder findOrder(List<RecruitOrder> orders, String orderId) {
		for (RecruitOrder order : orders) {
			if (order.id().toString().equals(orderId)) {
				return order;
			}
		}
		return null;
	}

	private static @Nullable ServerLevel dimension(MinecraftServer server, String dimension) {
		ResourceLocation id = ResourceLocation.tryParse(dimension);
		if (id == null) {
			return null;
		}
		ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, id);
		return server.getLevel(key);
	}

	private static ProvinceScreenPayload screenPayload(ServerPlayer player, Province province) {
		CityConfig config = CityConfig.get();
		int living = livingGarrison(player.server, province);
		int pending = province.pendingCount();
		int cap = Math.max(0, province.level()) * config.unitsPerLevel;
		boolean admin = player.hasPermissions(2);
		boolean nomosiki = NomosikiCompat.loaded();
		boolean leader = province.claimed() && NomosikiCompat.isOwner(player.server, player.getUUID(), province.faction());
		boolean member = province.claimed() && NomosikiCompat.isMember(player.server, player.getUUID(), province.faction());
		String ownFaction = nomosiki ? NomosikiCompat.playerFaction(player.server, player.getUUID()) : null;
		boolean canRegister = nomosiki && !province.claimed() && ownFaction != null && NomosikiCompat.isOwner(player.server, player.getUUID(), ownFaction);
		boolean canCapture = nomosiki && province.claimed() && ownFaction != null
			&& !ownFaction.equalsIgnoreCase(province.faction())
			&& NomosikiCompat.isOwner(player.server, player.getUUID(), ownFaction)
			&& NomosikiCompat.isWartimeActive(player.server)
			&& NomosikiCompat.areFactionsAtWar(player.server, ownFaction, province.faction());
		boolean canReligion = admin;
		boolean canRequestLevel = nomosiki && member && !admin && province.level() < 5;
		boolean canRequestReligion = nomosiki && member && !admin && province.level() >= 3;
		boolean canHire = nomosiki && member;
		DistrictScan.Counts counts = DistrictScan.scan(player.serverLevel(), province.pos(), province.radius());
		List<String> recruitIds = new ArrayList<>();
		List<Integer> recruitValues = new ArrayList<>();
		for (RecruitType type : RecruitType.values()) {
			if (type.unlockedAt(province.level(), province.religion())) {
				recruitIds.add(type.id());
				recruitValues.add(type.value());
			}
		}
		long now = player.server.overworld().getGameTime();
		List<ProvinceScreenPayload.OrderView> orders = orderViews(province.orders(), now);
		List<ProvinceScreenPayload.OrderView> workerOrders = orderViews(province.workerOrders(), now);
		List<ItemStack> granary = new ArrayList<>();
		for (ItemStack stack : province.granary()) {
			granary.add(stack.copy());
		}
		return new ProvinceScreenPayload(
			province.pos(),
			province.name(),
			province.faction(),
			province.level(),
			province.religion().id(),
			province.radius(),
			living,
			pending,
			cap,
			counts.miners(),
			counts.farmers(),
			counts.lumberjacks(),
			counts.couriers(),
			counts.breeders(),
			counts.ships(),
			canRegister,
			canReligion,
			admin,
			canHire,
			nomosiki,
			config.emeraldsPerValue,
			config.secondsPerValue,
			Math.round(config.saturationPerValue * 10.0F),
			Math.round(config.minFoodSaturation * 10.0F),
			Math.round(config.minDurationFraction * 100.0F),
			Math.round(config.rushSaturationChunk * 10.0F),
			Math.round(Payments.availableFood(province.granary(), config.minFoodSaturation) * 10.0F),
			granary,
			recruitIds,
			recruitValues,
			orders,
			canCapture,
			captureSecondsLeft(player, province),
			WorkersCompat.loaded(),
			province.pendingWorkerCount(),
			Math.max(0, province.level()) * config.workersPerLevel,
			workerOrders,
			nomosiki ? NomosikiCompat.factionDye(player.server, province.faction()) : ItemStack.EMPTY,
			nomosiki ? NomosikiCompat.factionBanner(player.server, province.faction()) : ItemStack.EMPTY,
			canRequestLevel,
			province.levelRequestPending(),
			canRequestReligion,
			province.religionRequestPending(),
			counts.fishers()
		);
	}

	private static List<ProvinceScreenPayload.OrderView> orderViews(List<RecruitOrder> source, long now) {
		List<ProvinceScreenPayload.OrderView> orders = new ArrayList<>();
		for (RecruitOrder order : source) {
			int seconds = (int) Math.max(0L, (order.readyAt() - now) / 20L);
			int baseSeconds = (int) Math.max(1L, order.baseTicks() / 20L);
			orders.add(new ProvinceScreenPayload.OrderView(order.id().toString(), order.typeId(), order.count(), seconds, baseSeconds, order.buyerName()));
		}
		return orders;
	}

	private static ProvinceListPayload listPayload(MinecraftServer server) {
		List<ProvinceListPayload.Row> rows = new ArrayList<>();
		for (Province province : ProvinceSavedData.get(server).all()) {
			int cap = Math.max(0, province.level()) * CityConfig.get().unitsPerLevel;
			rows.add(new ProvinceListPayload.Row(
				province.name(),
				province.faction(),
				province.level(),
				province.religion().id(),
				province.dimension(),
				province.pos().getX(),
				province.pos().getY(),
				province.pos().getZ(),
				livingGarrison(server, province),
				cap,
				province.pendingCount()
			));
		}
		return new ProvinceListPayload(rows);
	}

	public static String cleanName(String raw) {
		if (raw == null) {
			return "";
		}
		return raw.trim().replaceAll("\\s+", " ");
	}

	public static boolean validName(String name) {
		if (name.isEmpty() || name.length() > 32) {
			return false;
		}
		for (int i = 0; i < name.length(); i++) {
			char c = name.charAt(i);
			if (c == '"' || c == '\\' || Character.isISOControl(c)) {
				return false;
			}
		}
		return true;
	}

	public static String levelKey(int level) {
		return "level.nomos-city." + Mth.clamp(level, 0, 5);
	}

	public static Component displayName(Province province) {
		if (province.name().isEmpty()) {
			return Component.translatable("gui.nomos-city.unclaimed");
		}
		return Component.literal(province.name());
	}

	public static void startCapture(ServerPlayer player, BlockPos pos) {
		Province province = requireNear(player, pos);
		if (province == null) {
			return;
		}
		if (!province.claimed()) {
			tell(player, "message.nomos-city.capture_unclaimed");
			return;
		}
		if (!NomosikiCompat.loaded()) {
			tell(player, "message.nomos-city.need_nomosiki");
			return;
		}
		String own = NomosikiCompat.playerFaction(player.server, player.getUUID());
		if (own == null || own.isEmpty() || !NomosikiCompat.isOwner(player.server, player.getUUID(), own)) {
			tell(player, "message.nomos-city.not_leader");
			return;
		}
		if (own.equalsIgnoreCase(province.faction())) {
			tell(player, "message.nomos-city.capture_own");
			return;
		}
		if (!NomosikiCompat.isWartimeActive(player.server)) {
			tell(player, "message.nomos-city.capture_need_wartime");
			return;
		}
		if (!NomosikiCompat.areFactionsAtWar(player.server, own, province.faction())) {
			tell(player, "message.nomos-city.capture_need_war");
			return;
		}
		Capture existing = CAPTURES.get(province.id());
		if (existing != null && !existing.leaderId.equals(player.getUUID())) {
			tell(player, "message.nomos-city.capture_busy");
			return;
		}
		for (Capture other : CAPTURES.values()) {
			if (other.leaderId.equals(player.getUUID()) && !other.provinceId.equals(province.id())) {
				tell(player, "message.nomos-city.capture_other");
				return;
			}
		}
		if (existing == null) {
			int seconds = CityConfig.get().captureSeconds;
			CAPTURES.put(province.id(), new Capture(
				province.id(), player.getUUID(), own, province.faction(), System.currentTimeMillis(), seconds));
			tell(player, "message.nomos-city.capture_started", displayName(province), seconds);
			NomosikiCompat.notifyCapture(player.server, own, province.faction(), province.name(), true);
		}
		open(player, pos);
	}

	private static void tickCaptures(MinecraftServer server) {
		if (CAPTURES.isEmpty()) {
			return;
		}
		long now = System.currentTimeMillis();
		boolean wartime = NomosikiCompat.isWartimeActive(server);
		Iterator<Capture> captures = CAPTURES.values().iterator();
		while (captures.hasNext()) {
			Capture capture = captures.next();
			Province province = findProvince(server, capture.provinceId);
			ServerPlayer leader = server.getPlayerList().getPlayer(capture.leaderId);
			boolean atWar = province != null && NomosikiCompat.areFactionsAtWar(server, capture.attacker, province.faction());
			boolean holding = leader != null && leader.isAlive() && province != null && near(leader, province);
			boolean sameOwner = province != null && province.claimed() && province.faction().equalsIgnoreCase(capture.defender);
			if (!wartime || !atWar || !holding || !sameOwner) {
				captures.remove();
				if (leader != null) {
					tell(leader, "message.nomos-city.capture_reset");
				}
				continue;
			}
			int left = capture.seconds - (int) ((now - capture.startedAtMs) / 1000L);
			if (left > 0) {
				leader.displayClientMessage(Component.translatable("message.nomos-city.capture_progress", left), true);
				continue;
			}
			captures.remove();
			finishCapture(server, province, capture, leader);
		}
	}

	private static void finishCapture(MinecraftServer server, Province province, Capture capture, ServerPlayer leader) {
		for (UUID id : List.copyOf(province.garrison())) {
			Entity entity = findLoaded(server, id);
			if (entity != null) {
				entity.discard();
			}
		}
		province.garrison().clear();
		province.orders().clear();
		province.workerOrders().clear();
		province.faction(capture.attacker);
		ProvinceSavedData.get(server).setDirty();
		BlueMapCompat.refresh(server);
		server.getPlayerList().broadcastSystemMessage(
			Component.translatable("message.nomos-city.captured", displayName(province), capture.defender, capture.attacker),
			false);
		NomosikiCompat.notifyCapture(server, capture.attacker, capture.defender, province.name(), false);
		if (leader != null && near(leader, province)) {
			open(leader, province.pos());
		}
	}

	private static int captureSecondsLeft(ServerPlayer player, Province province) {
		Capture capture = CAPTURES.get(province.id());
		if (capture == null || !capture.leaderId.equals(player.getUUID())) {
			return 0;
		}
		int left = capture.seconds - (int) ((System.currentTimeMillis() - capture.startedAtMs) / 1000L);
		return Math.max(left, 0);
	}

	private static @Nullable Province findProvince(MinecraftServer server, UUID id) {
		for (Province province : ProvinceSavedData.get(server).all()) {
			if (province.id().equals(id)) {
				return province;
			}
		}
		return null;
	}

	private static void tell(ServerPlayer player, String key, Object... args) {
		player.sendSystemMessage(Component.translatable(key, args));
	}

	private record Capture(UUID provinceId, UUID leaderId, String attacker, String defender, long startedAtMs, int seconds) {
	}
}
