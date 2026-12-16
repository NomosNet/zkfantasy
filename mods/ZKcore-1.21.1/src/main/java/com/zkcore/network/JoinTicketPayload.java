package com.zkcore.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record JoinTicketPayload(String ticket) implements CustomPacketPayload {
	public static final Type<JoinTicketPayload> TYPE =
		new Type<>(ResourceLocation.fromNamespaceAndPath("zklauncher", "join_ticket"));
	public static final StreamCodec<RegistryFriendlyByteBuf, JoinTicketPayload> CODEC = StreamCodec.of(
		(buf, payload) -> buf.writeUtf(payload.ticket),
		buf -> new JoinTicketPayload(buf.readUtf())
	);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
