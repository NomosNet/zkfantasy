package com.zkshogun.nomoscity.network;

import com.zkshogun.nomoscity.NomosCity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ClaimChunkPayload(String provinceName) implements CustomPacketPayload {
	public static final Type<ClaimChunkPayload> TYPE = new Type<>(NomosCity.id("claim_chunk"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ClaimChunkPayload> CODEC = StreamCodec.of(
		ClaimChunkPayload::encode,
		ClaimChunkPayload::decode
	);

	private static void encode(RegistryFriendlyByteBuf buf, ClaimChunkPayload payload) {
		buf.writeUtf(payload.provinceName == null ? "" : payload.provinceName, 64);
	}

	private static ClaimChunkPayload decode(RegistryFriendlyByteBuf buf) {
		return new ClaimChunkPayload(buf.readUtf(64));
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
