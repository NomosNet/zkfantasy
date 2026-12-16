package com.zkshogun.zkship.network;

import com.zkshogun.zkship.ZkShip;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ShipMinePayload(int entityId, BlockPos local) implements CustomPacketPayload {
	public static final Type<ShipMinePayload> TYPE = new Type<>(ZkShip.id("ship_mine"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ShipMinePayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, ShipMinePayload::entityId,
			BlockPos.STREAM_CODEC, ShipMinePayload::local,
			ShipMinePayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
