package com.zkshogun.nomoscity.network;

import com.zkshogun.nomoscity.NomosCity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.ArrayList;
import java.util.List;

public record ClaimChunkChoicesPayload(List<String> names) implements CustomPacketPayload {
	public static final int MAX_NAMES = 8;
	public static final Type<ClaimChunkChoicesPayload> TYPE = new Type<>(NomosCity.id("claim_chunk_choices"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ClaimChunkChoicesPayload> CODEC = StreamCodec.of(
		ClaimChunkChoicesPayload::encode,
		ClaimChunkChoicesPayload::decode
	);

	private static void encode(RegistryFriendlyByteBuf buf, ClaimChunkChoicesPayload payload) {
		List<String> names = payload.names == null ? List.of() : payload.names;
		int size = Math.min(names.size(), MAX_NAMES);
		buf.writeVarInt(size);
		for (int i = 0; i < size; i++) {
			String name = names.get(i);
			buf.writeUtf(name == null ? "" : name, 64);
		}
	}

	private static ClaimChunkChoicesPayload decode(RegistryFriendlyByteBuf buf) {
		int size = Math.min(buf.readVarInt(), MAX_NAMES);
		List<String> names = new ArrayList<>(size);
		for (int i = 0; i < size; i++) {
			names.add(buf.readUtf(64));
		}
		return new ClaimChunkChoicesPayload(List.copyOf(names));
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
