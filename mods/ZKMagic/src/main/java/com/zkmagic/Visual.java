package com.zkmagic;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

record Visual(Stage stage, MagicApi.School school, String spell, int caster, int anchor,
              Vec3 point, float yaw, int ticks, float opacity) implements CustomPacketPayload {
    enum Stage { OPEN, CHARGE, RELEASE, CANCEL, ORBIT_LEFT }
    static final Type<Visual> ID=new Type<>(ResourceLocation.fromNamespaceAndPath("zkmagic","visual"));
    static final StreamCodec<RegistryFriendlyByteBuf,Visual> CODEC=StreamCodec.of((buf,v)->{
        buf.writeEnum(v.stage);buf.writeEnum(v.school);buf.writeUtf(v.spell,128);
        buf.writeVarInt(v.caster);buf.writeVarInt(v.anchor);buf.writeVec3(v.point);
        buf.writeFloat(v.yaw);buf.writeVarInt(v.ticks);buf.writeFloat(v.opacity);
    },buf->new Visual(buf.readEnum(Stage.class),buf.readEnum(MagicApi.School.class),buf.readUtf(128),
        buf.readVarInt(),buf.readVarInt(),buf.readVec3(),buf.readFloat(),buf.readVarInt(),buf.readFloat()));
    public Type<Visual> type(){return ID;}

    static void send(LivingEntity caster,MagicApi.School school,Stage stage,Cast cast,int ticks,Vec3 point){
        if(Settings.intensity<=0 && stage!=Stage.CANCEL)return;
        int anchor=caster.getId();
        if(stage==Stage.RELEASE){
            anchor=cast.id.equals("shell")?caster.getId():switch(Effects.aims.getOrDefault(cast.id,Effects.Aim.SELF)){
                case SELF -> caster.getId();
                case FOE,ALLY,ANY,RAY -> cast.t==caster ? -1 : cast.t.getId();
                default -> -1;
            };
        }
        var packet=new Visual(stage,school,cast==null?"":cast.id,caster.getId(),anchor,
            point==null?caster.position():point,caster.getYRot(),ticks,(float)Math.min(1,Settings.intensity));
        for(var player:PlayerLookup.tracking(caster))deliver(player,packet);
        if(caster instanceof ServerPlayer player)deliver(player,packet);
    }
    private static void deliver(ServerPlayer player,Visual packet){
        if(ServerPlayNetworking.canSend(player,ID))ServerPlayNetworking.send(player,packet);
    }
    // Resolve expendable nodes before the ability consumes them.
    static Vec3 origin(Cast x){
        if(Effects.aims.get(x.id)==Effects.Aim.NODE){
            var nodes=Elf.owned(x);
            if(!nodes.isEmpty())return nodes.getFirst().pos();
        }
        if(Effects.aims.get(x.id)==Effects.Aim.GRAVE){
            var grave=Graves.closest(x);
            return grave==null||x.id.equals("shell")?x.c.position():grave;
        }
        return x.c!=x.t?x.t.position():x.point;
    }
    static void cancel(LivingEntity e,MagicApi.School school){
        send(e,school,Stage.CANCEL,null,0,null);
    }
}
