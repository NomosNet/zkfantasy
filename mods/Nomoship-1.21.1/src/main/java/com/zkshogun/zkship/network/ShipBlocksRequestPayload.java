package com.zkshogun.zkship.network;

import com.zkshogun.zkship.ZkShip;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ShipBlocksRequestPayload(int entityId) implements CustomPacketPayload {
	public static final Type<ShipBlocksRequestPayload> TYPE = new Type<>(ZkShip.id("ship_blocks_request"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ShipBlocksRequestPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, ShipBlocksRequestPayload::entityId,
			ShipBlocksRequestPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
