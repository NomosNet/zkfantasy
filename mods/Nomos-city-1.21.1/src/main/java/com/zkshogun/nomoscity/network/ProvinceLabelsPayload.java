package com.zkshogun.nomoscity.network;

import com.zkshogun.nomoscity.NomosCity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

public record ProvinceLabelsPayload(String dimension, List<Label> labels) implements CustomPacketPayload {
	public record Label(
		BlockPos pos,
		String name,
		String faction,
		int level,
		String religion,
		int garrison,
		int cap,
		int shortestSeconds
	) {
	}

	public static final Type<ProvinceLabelsPayload> TYPE = new Type<>(NomosCity.id("province_labels"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ProvinceLabelsPayload> CODEC = StreamCodec.of(
		ProvinceLabelsPayload::encode,
		ProvinceLabelsPayload::decode
	);

	private static void encode(RegistryFriendlyByteBuf buf, ProvinceLabelsPayload payload) {
		buf.writeUtf(payload.dimension, 64);
		buf.writeVarInt(payload.labels.size());
		for (Label label : payload.labels) {
			buf.writeBlockPos(label.pos);
			buf.writeUtf(label.name, 32);
			buf.writeUtf(label.faction, 32);
			buf.writeVarInt(label.level);
			buf.writeUtf(label.religion, 32);
			buf.writeVarInt(label.garrison);
			buf.writeVarInt(label.cap);
			buf.writeVarInt(label.shortestSeconds);
		}
	}

	private static ProvinceLabelsPayload decode(RegistryFriendlyByteBuf buf) {
		String dimension = buf.readUtf(64);
		int count = Math.min(128, buf.readVarInt());
		List<Label> labels = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			labels.add(new Label(
				buf.readBlockPos(),
				buf.readUtf(32),
				buf.readUtf(32),
				buf.readVarInt(),
				buf.readUtf(32),
				buf.readVarInt(),
				buf.readVarInt(),
				buf.readVarInt()
			));
		}
		return new ProvinceLabelsPayload(dimension, labels);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
