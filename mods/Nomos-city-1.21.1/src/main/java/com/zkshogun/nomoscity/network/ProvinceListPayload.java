package com.zkshogun.nomoscity.network;

import com.zkshogun.nomoscity.NomosCity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

public record ProvinceListPayload(List<Row> rows) implements CustomPacketPayload {
	public record Row(
		String name,
		String faction,
		int level,
		String religion,
		String dimension,
		int x,
		int y,
		int z,
		int garrison,
		int cap,
		int pending
	) {
	}

	public static final Type<ProvinceListPayload> TYPE = new Type<>(NomosCity.id("province_list"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ProvinceListPayload> CODEC = StreamCodec.of(
		ProvinceListPayload::encode,
		ProvinceListPayload::decode
	);

	private static void encode(RegistryFriendlyByteBuf buf, ProvinceListPayload payload) {
		buf.writeVarInt(payload.rows.size());
		for (Row row : payload.rows) {
			buf.writeUtf(row.name, 32);
			buf.writeUtf(row.faction, 32);
			buf.writeVarInt(row.level);
			buf.writeUtf(row.religion, 32);
			buf.writeUtf(row.dimension, 64);
			buf.writeVarInt(row.x);
			buf.writeVarInt(row.y);
			buf.writeVarInt(row.z);
			buf.writeVarInt(row.garrison);
			buf.writeVarInt(row.cap);
			buf.writeVarInt(row.pending);
		}
	}

	private static ProvinceListPayload decode(RegistryFriendlyByteBuf buf) {
		int count = Math.min(512, buf.readVarInt());
		List<Row> rows = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			rows.add(new Row(
				buf.readUtf(32),
				buf.readUtf(32),
				buf.readVarInt(),
				buf.readUtf(32),
				buf.readUtf(64),
				buf.readVarInt(),
				buf.readVarInt(),
				buf.readVarInt(),
				buf.readVarInt(),
				buf.readVarInt(),
				buf.readVarInt()
			));
		}
		return new ProvinceListPayload(rows);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
