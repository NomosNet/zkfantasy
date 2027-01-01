package com.zkmagic;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

record Flight(String spell, Vec3 from, Vec3 to, int step, float intensity) implements CustomPacketPayload {
    static final Type<Flight> ID=new Type<>(ResourceLocation.fromNamespaceAndPath("zkmagic","flight"));
    static final StreamCodec<RegistryFriendlyByteBuf,Flight> CODEC=StreamCodec.of((buf,f)->{
        buf.writeUtf(f.spell,16);buf.writeVec3(f.from);buf.writeVec3(f.to);
        buf.writeVarInt(f.step);buf.writeFloat(f.intensity);
    },buf->new Flight(buf.readUtf(16),buf.readVec3(),buf.readVec3(),buf.readVarInt(),buf.readFloat()));
    public Type<Flight> type(){return ID;}
}
