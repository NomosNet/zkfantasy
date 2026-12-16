package com.zkshogun.nomoscity.network;

import com.zkshogun.nomoscity.NomosCity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ProvinceActionPayload(BlockPos pos, String action, String arg, int amount) implements CustomPacketPayload {
	public static final Type<ProvinceActionPayload> TYPE = new Type<>(NomosCity.id("province_action"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ProvinceActionPayload> CODEC = StreamCodec.of(
		ProvinceActionPayload::encode,
		ProvinceActionPayload::decode
	);

	private static void encode(RegistryFriendlyByteBuf buf, ProvinceActionPayload payload) {
		buf.writeBlockPos(payload.pos);
		buf.writeUtf(payload.action, 32);
		buf.writeUtf(payload.arg == null ? "" : payload.arg, 64);
		buf.writeVarInt(payload.amount);
	}

	private static ProvinceActionPayload decode(RegistryFriendlyByteBuf buf) {
		return new ProvinceActionPayload(buf.readBlockPos(), buf.readUtf(32), buf.readUtf(64), buf.readVarInt());
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
