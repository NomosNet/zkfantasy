package com.zkmagic;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

record Shape(int color,int samples,Vec3 start,Vec3 end,float radius) implements CustomPacketPayload {
    static final Type<Shape> ID=new Type<>(ResourceLocation.fromNamespaceAndPath("zkmagic","shape"));
    static final StreamCodec<RegistryFriendlyByteBuf,Shape> CODEC=StreamCodec.of((buf,s)->{
        buf.writeInt(s.color);buf.writeByte(s.samples);buf.writeVec3(s.start);buf.writeVec3(s.end);buf.writeFloat(s.radius);
    },buf->new Shape(buf.readInt(),buf.readUnsignedByte(),buf.readVec3(),buf.readVec3(),buf.readFloat()));
    public Type<Shape> type(){return ID;}
    Vec3 at(int i){
        if(radius<0)return start.lerp(end,(double)i/samples);
        double angle=i*2*Math.PI/samples;
        return start.add(radius*Math.cos(angle),0,radius*Math.sin(angle));
    }
}
