package com.example.network;

import java.util.UUID;

import com.example.Skinzk;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SkinSyncPayload(UUID playerId, boolean slim, byte[] png) implements CustomPacketPayload {
	public static final Type<SkinSyncPayload> TYPE = new Type<>(Skinzk.id("skin_sync"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SkinSyncPayload> CODEC = StreamCodec.of(
		SkinSyncPayload::encode,
		SkinSyncPayload::decode
	);

	private static void encode(RegistryFriendlyByteBuf buf, SkinSyncPayload payload) {
		buf.writeUUID(payload.playerId);
		buf.writeBoolean(payload.slim);
		buf.writeByteArray(payload.png);
	}

	private static SkinSyncPayload decode(RegistryFriendlyByteBuf buf) {
		return new SkinSyncPayload(buf.readUUID(), buf.readBoolean(), buf.readByteArray());
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
