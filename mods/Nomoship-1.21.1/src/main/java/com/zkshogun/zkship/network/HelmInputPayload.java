package com.zkshogun.zkship.network;

import com.zkshogun.zkship.ZkShip;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record HelmInputPayload(int entityId, float forward, float turn) implements CustomPacketPayload {
	public static final Type<HelmInputPayload> TYPE = new Type<>(ZkShip.id("helm_input"));
	public static final StreamCodec<RegistryFriendlyByteBuf, HelmInputPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, HelmInputPayload::entityId,
			ByteBufCodecs.FLOAT, HelmInputPayload::forward,
			ByteBufCodecs.FLOAT, HelmInputPayload::turn,
			HelmInputPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
