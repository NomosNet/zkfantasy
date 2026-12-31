package com.zkmagic;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record Wire(String text) implements CustomPacketPayload {
    static final Type<Wire> ID = new Type<>(ResourceLocation.fromNamespaceAndPath("zkmagic","circle"));
    static final StreamCodec<RegistryFriendlyByteBuf,Wire> CODEC =
        StreamCodec.composite(ByteBufCodecs.stringUtf8(8192), Wire::text, Wire::new);
    public Type<Wire> type() { return ID; }
}
