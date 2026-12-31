package com.zkmagic;

import java.util.*;
import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.*;
import net.minecraft.network.chat.Component;
import static com.zkmagic.MagicApi.*;
import static com.zkmagic.MagicApi.School.*;
import static java.lang.Math.*;

import net.minecraft.core.particles.*;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.spell_engine.utils.AnimationHelper;
import net.spell_engine.api.spell.fx.PlayerAnimation;
import net.spell_engine.internals.casting.SpellCast;
final class Fx {
    static final Map<String,SimpleParticleType> bolts=new HashMap<>();
    static void init(){
        for(String id:List.of("ember","chill")){
            var type=net.fabricmc.fabric.api.particle.v1.FabricParticleTypes.simple();
            net.minecraft.core.Registry.register(net.minecraft.core.registries.BuiltInRegistries.PARTICLE_TYPE,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("zkmagic",id),type);
            bolts.put(id,type);
        }
    }
    static ParticleOptions kind(School s){
        return switch(s){
            case HUMAN->ParticleTypes.END_ROD; case ELF->ParticleTypes.ENCHANT;
            case DEMON->ParticleTypes.FLAME; case DWARF->ParticleTypes.SMOKE;
            case UNDEAD->ParticleTypes.SOUL_FIRE_FLAME; case ATLANTEAN->ParticleTypes.SPLASH;
            case BEASTFOLK->ParticleTypes.HAPPY_VILLAGER; case ORC->ParticleTypes.ELECTRIC_SPARK;
        };
    }
    static void burst(ServerLevel w,School s,Vec3 p){
        if(Settings.intensity>0)w.sendParticles(kind(s),p.x,p.y,p.z,(int)ceil(8*Settings.intensity),.3,.4,.3,.03);
    }
    static void shape(ServerLevel w,Shape shape){
        if(shape.samples()<1)return;
        var center=shape.start().lerp(shape.end(),.5);
        for(var p:PlayerLookup.around(w,center,40+shape.start().distanceTo(center)))
            net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,shape);
    }
    static void dot(ServerLevel w,School s,Vec3 p){
        if(Settings.intensity==0)return;
        int rgb=s.color;
        w.sendParticles(new DustParticleOptions(new org.joml.Vector3f((rgb>>16)/255f,((rgb>>8)&255)/255f,(rgb&255)/255f),1),p.x,p.y+.12,p.z,1,0,0,0,0);
    }
    static void ring(ServerLevel w,School s,Vec3 p,double r){
        int n=(int)ceil(12*Settings.intensity);
        shape(w,new Shape(s.color,n,p,p,(float)r));
    }
    static void line(ServerLevel w,School s,Vec3 a,Vec3 b){
        int n=(int)ceil(min(16,a.distanceTo(b)*2)*Settings.intensity);
        shape(w,new Shape(s.color,n,a,b,-1));
    }
    static void form(Entity e,int model){
        var message=new Wire("form:"+e.getId()+":"+model);
        for(var p:PlayerLookup.tracking(e))net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,message);
        if(e instanceof ServerPlayer p)net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,message);
    }
    static void release(Cast x){
        burst(x.w,x.school,x.point);
        x.sound(x.start,switch(x.school){
            case HUMAN->SoundEvents.BELL_BLOCK; case ELF->SoundEvents.AMETHYST_CLUSTER_BREAK;
            case DEMON->SoundEvents.BLAZE_SHOOT; case DWARF->SoundEvents.PISTON_EXTEND;
            case UNDEAD->SoundEvents.SOUL_ESCAPE.value();case ATLANTEAN->SoundEvents.PLAYER_SPLASH;
            case BEASTFOLK->SoundEvents.WOLF_HOWL;case ORC->SoundEvents.LIGHTNING_BOLT_THUNDER;
        });
        if(x.c instanceof ServerPlayer p)AnimationHelper.sendAnimation(p,PlayerLookup.tracking(p),
            SpellCast.Animation.RELEASE,new PlayerAnimation("spell_engine:one_handed_area_release"),1);
        else x.c.swing(net.minecraft.world.InteractionHand.MAIN_HAND,true);
    }
}
