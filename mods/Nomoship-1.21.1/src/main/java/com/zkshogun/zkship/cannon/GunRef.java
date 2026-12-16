package com.zkshogun.zkship.cannon;

import com.zkshogun.zkship.ship.ShipEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record GunRef(boolean onShip, int shipId, BlockPos pos, boolean mortar) {
	public static final StreamCodec<RegistryFriendlyByteBuf, GunRef> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.BOOL, GunRef::onShip,
			ByteBufCodecs.VAR_INT, GunRef::shipId,
			BlockPos.STREAM_CODEC, GunRef::pos,
			ByteBufCodecs.BOOL, GunRef::mortar,
			GunRef::new);

	public static GunRef world(BlockPos pos, boolean mortar) {
		return new GunRef(false, -1, pos, mortar);
	}

	public ShipEntity ship(net.minecraft.world.level.Level level) {
		if (!onShip || !(level.getEntity(shipId) instanceof ShipEntity ship)) {
			return null;
		}
		return ship;
	}
}
