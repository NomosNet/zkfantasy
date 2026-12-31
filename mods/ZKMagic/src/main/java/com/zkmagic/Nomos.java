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

import java.lang.reflect.Method;
import net.minecraft.server.MinecraftServer;

/** Optional adapter. Only public, unmapped Nomosiki methods are resolved. */
final class Nomos implements Rules {
    private final Class<?> unit;
    private final Method owner,diplomacy,faction,allied,war;
    Nomos() throws ReflectiveOperationException {
        unit=Class.forName("com.nomosiki.entity.NomosikEntity");
        owner=unit.getMethod("getOwnerUUID");
        var service=Class.forName("com.nomosiki.faction.FactionService");
        diplomacy=service.getMethod("diplomacy",MinecraftServer.class);
        var type=diplomacy.getReturnType();
        faction=type.getMethod("factionOf",UUID.class);
        allied=type.getMethod("areAllied",String.class,String.class);
        war=type.getMethod("areAtWar",UUID.class,UUID.class);
    }
    UUID id(LivingEntity e){
        if(e instanceof TamableAnimal pet)return pet.getOwnerUUID();
        if(e instanceof ServerPlayer)return e.getUUID();
        if(!unit.isInstance(e))return null;
        try{return (UUID)owner.invoke(e);}catch(ReflectiveOperationException ex){throw new IllegalStateException(ex);}
    }
    String faction(LivingEntity e){
        UUID key=id(e);if(key==null)return null;
        try{return (String)faction.invoke(diplomacy.invoke(null,e.getServer()),key);}
        catch(ReflectiveOperationException ex){throw new IllegalStateException(ex);}
    }
    public String kingdom(LivingEntity e){
        String f=faction(e);return f==null||f.isBlank()?Rules.super.kingdom(e):f;
    }
    public boolean allies(LivingEntity a,LivingEntity b){
        if(Rules.super.allies(a,b))return true;
        if(id(a)!=null&&id(a).equals(id(b)))return true;
        String u=faction(a),v=faction(b);
        if(u==null||v==null||u.isBlank()||v.isBlank())return false;
        try{return u.equals(v)||(boolean)allied.invoke(diplomacy.invoke(null,a.getServer()),u,v);}
        catch(ReflectiveOperationException ex){throw new IllegalStateException(ex);}
    }
    public boolean allowed(LivingEntity a,BlockPos pos,LivingEntity b){
        if(!Rules.super.allowed(a,pos,b))return false;
        if(b==null||a==b||id(a)==null||id(b)==null||allies(a,b))return true;
        String u=faction(a),v=faction(b);if(u==null||v==null||u.isBlank()||v.isBlank())return true;
        try{return (boolean)war.invoke(diplomacy.invoke(null,a.getServer()),id(a),id(b));}
        catch(ReflectiveOperationException ex){throw new IllegalStateException(ex);}
    }
}
