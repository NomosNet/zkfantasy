package com.zkshogun.nomoscity.network;

import com.zkshogun.nomoscity.NomosCity;
import com.zkshogun.nomoscity.province.Province;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public record ProvinceScreenPayload(
	BlockPos pos,
	String name,
	String faction,
	int level,
	String religion,
	int radius,
	int garrison,
	int pending,
	int cap,
	int miners,
	int farmers,
	int lumberjacks,
	int couriers,
	int breeders,
	int ships,
	boolean canRegister,
	boolean canReligion,
	boolean canAdmin,
	boolean canHire,
	boolean nomosikiLoaded,
	int emeraldsPerValue,
	int secondsPerValue,
	int saturationTimes10,
	int minFoodTimes10,
	int minDurationPercent,
	int rushChunkTimes10,
	int granarySaturationTimes10,
	List<ItemStack> granary,
	List<String> recruitIds,
	List<Integer> recruitValues,
	List<OrderView> orders,
	boolean canCapture,
	int captureSecondsLeft,
	boolean workersLoaded,
	int workerPending,
	int workerCap,
	List<OrderView> workerOrders,
	ItemStack factionDye,
	ItemStack factionBanner,
	boolean canRequestLevel,
	boolean levelRequestPending,
	boolean canRequestReligion,
	boolean religionRequestPending,
	int fishers
) implements CustomPacketPayload {
	public record OrderView(String id, String typeId, int count, int secondsLeft, int baseSeconds, String buyer) {
	}

	public static final Type<ProvinceScreenPayload> TYPE = new Type<>(NomosCity.id("province_screen"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ProvinceScreenPayload> CODEC = StreamCodec.of(
		ProvinceScreenPayload::encode,
		ProvinceScreenPayload::decode
	);

	private static void encode(RegistryFriendlyByteBuf buf, ProvinceScreenPayload payload) {
		buf.writeBlockPos(payload.pos);
		buf.writeUtf(clip(payload.name, 32), 32);
		buf.writeUtf(clip(payload.faction, 32), 32);
		buf.writeVarInt(payload.level);
		buf.writeUtf(clip(payload.religion, 32), 32);
		buf.writeVarInt(payload.radius);
		buf.writeVarInt(payload.garrison);
		buf.writeVarInt(payload.pending);
		buf.writeVarInt(payload.cap);
		buf.writeVarInt(payload.miners);
		buf.writeVarInt(payload.farmers);
		buf.writeVarInt(payload.lumberjacks);
		buf.writeVarInt(payload.couriers);
		buf.writeVarInt(payload.breeders);
		buf.writeVarInt(payload.ships);
		buf.writeBoolean(payload.canRegister);
		buf.writeBoolean(payload.canReligion);
		buf.writeBoolean(payload.canAdmin);
		buf.writeBoolean(payload.canHire);
		buf.writeBoolean(payload.nomosikiLoaded);
		buf.writeVarInt(payload.emeraldsPerValue);
		buf.writeVarInt(payload.secondsPerValue);
		buf.writeVarInt(payload.saturationTimes10);
		buf.writeVarInt(payload.minFoodTimes10);
		buf.writeVarInt(payload.minDurationPercent);
		buf.writeVarInt(payload.rushChunkTimes10);
		buf.writeVarInt(payload.granarySaturationTimes10);
		buf.writeVarInt(payload.granary.size());
		for (ItemStack stack : payload.granary) {
			ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, stack);
		}
		buf.writeVarInt(payload.recruitIds.size());
		for (int i = 0; i < payload.recruitIds.size(); i++) {
			buf.writeUtf(clip(payload.recruitIds.get(i), 64), 64);
			buf.writeVarInt(payload.recruitValues.get(i));
		}
		writeOrders(buf, payload.orders);
		buf.writeBoolean(payload.canCapture);
		buf.writeVarInt(Math.max(0, payload.captureSecondsLeft));
		buf.writeBoolean(payload.workersLoaded);
		buf.writeVarInt(payload.workerPending);
		buf.writeVarInt(payload.workerCap);
		writeOrders(buf, payload.workerOrders);
		ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, payload.factionDye == null ? ItemStack.EMPTY : payload.factionDye);
		ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, payload.factionBanner == null ? ItemStack.EMPTY : payload.factionBanner);
		buf.writeBoolean(payload.canRequestLevel);
		buf.writeBoolean(payload.levelRequestPending);
		buf.writeBoolean(payload.canRequestReligion);
		buf.writeBoolean(payload.religionRequestPending);
		buf.writeVarInt(payload.fishers);
	}

	private static void writeOrders(RegistryFriendlyByteBuf buf, List<OrderView> orders) {
		buf.writeVarInt(orders.size());
		for (OrderView order : orders) {
			buf.writeUtf(clip(order.id, 40), 40);
			buf.writeUtf(clip(order.typeId, 64), 64);
			buf.writeVarInt(order.count);
			buf.writeVarInt(order.secondsLeft);
			buf.writeVarInt(order.baseSeconds);
			buf.writeUtf(clip(order.buyer, 32), 32);
		}
	}

	private static String clip(String value, int max) {
		if (value == null || value.isEmpty()) {
			return "";
		}
		return value.length() <= max ? value : value.substring(0, max);
	}

	private static ProvinceScreenPayload decode(RegistryFriendlyByteBuf buf) {
		BlockPos pos = buf.readBlockPos();
		String name = buf.readUtf(32);
		String faction = buf.readUtf(32);
		int level = buf.readVarInt();
		String religion = buf.readUtf(32);
		int radius = buf.readVarInt();
		int garrison = buf.readVarInt();
		int pending = buf.readVarInt();
		int cap = buf.readVarInt();
		int miners = buf.readVarInt();
		int farmers = buf.readVarInt();
		int lumberjacks = buf.readVarInt();
		int couriers = buf.readVarInt();
		int breeders = buf.readVarInt();
		int ships = buf.readVarInt();
		boolean canRegister = buf.readBoolean();
		boolean canReligion = buf.readBoolean();
		boolean canAdmin = buf.readBoolean();
		boolean canHire = buf.readBoolean();
		boolean nomosikiLoaded = buf.readBoolean();
		int emeraldsPerValue = buf.readVarInt();
		int secondsPerValue = buf.readVarInt();
		int saturationTimes10 = buf.readVarInt();
		int minFoodTimes10 = buf.readVarInt();
		int minDurationPercent = buf.readVarInt();
		int rushChunkTimes10 = buf.readVarInt();
		int granarySaturationTimes10 = buf.readVarInt();
		int granaryCount = buf.readVarInt();
		List<ItemStack> granary = new ArrayList<>();
		for (int i = 0; i < granaryCount; i++) {
			ItemStack stack = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
			if (granary.size() < Province.GRANARY_SLOTS) {
				granary.add(stack);
			}
		}
		while (granary.size() < Province.GRANARY_SLOTS) {
			granary.add(ItemStack.EMPTY);
		}
		int recruitCount = buf.readVarInt();
		List<String> recruitIds = new ArrayList<>();
		List<Integer> recruitValues = new ArrayList<>();
		for (int i = 0; i < recruitCount; i++) {
			recruitIds.add(buf.readUtf(64));
			recruitValues.add(buf.readVarInt());
		}
		List<OrderView> orders = readOrders(buf);
		boolean canCapture = buf.readBoolean();
		int captureSecondsLeft = buf.readVarInt();
		boolean workersLoaded = buf.readBoolean();
		int workerPending = buf.readVarInt();
		int workerCap = buf.readVarInt();
		List<OrderView> workerOrders = readOrders(buf);
		ItemStack factionDye = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
		ItemStack factionBanner = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
		boolean canRequestLevel = buf.readBoolean();
		boolean levelRequestPending = buf.readBoolean();
		boolean canRequestReligion = buf.readBoolean();
		boolean religionRequestPending = buf.readBoolean();
		int fishers = buf.readVarInt();
		return new ProvinceScreenPayload(
			pos, name, faction, level, religion, radius, garrison, pending, cap,
			miners, farmers, lumberjacks, couriers, breeders, ships,
			canRegister, canReligion, canAdmin, canHire, nomosikiLoaded,
			emeraldsPerValue, secondsPerValue, saturationTimes10,
			minFoodTimes10, minDurationPercent, rushChunkTimes10, granarySaturationTimes10,
			granary, recruitIds, recruitValues, orders,
			canCapture, captureSecondsLeft,
			workersLoaded, workerPending, workerCap, workerOrders,
			factionDye, factionBanner,
			canRequestLevel, levelRequestPending, canRequestReligion, religionRequestPending,
			fishers
		);
	}

	private static List<OrderView> readOrders(RegistryFriendlyByteBuf buf) {
		int orderCount = buf.readVarInt();
		List<OrderView> orders = new ArrayList<>();
		for (int i = 0; i < orderCount; i++) {
			orders.add(new OrderView(
				buf.readUtf(40),
				buf.readUtf(64),
				buf.readVarInt(),
				buf.readVarInt(),
				buf.readVarInt(),
				buf.readUtf(32)
			));
		}
		return orders;
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
