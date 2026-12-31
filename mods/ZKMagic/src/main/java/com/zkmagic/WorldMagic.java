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

import net.minecraft.nbt.*;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

public final class WorldMagic extends SavedData {
    record Seal(String id,int charges){}
    final Map<BlockPos,Seal> doors=new HashMap<>();
    final Map<String,Long> cooldown=new HashMap<>();
    static WorldMagic get(ServerLevel w){
        return w.getDataStorage().computeIfAbsent(new Factory<>(WorldMagic::new,WorldMagic::load,null),"zkmagic");
    }
    static WorldMagic load(CompoundTag n,HolderLookup.Provider lookup){
        var result=new WorldMagic();
        var list=n.getList("doors",Tag.TAG_COMPOUND);
        for(int i=0;i<list.size();i++){
            var entry=list.getCompound(i);
            result.doors.put(BlockPos.of(entry.getLong("pos")),new Seal(entry.getString("id"),entry.getInt("charges")));
        }
        var times=n.getCompound("great");
        for(var key:times.getAllKeys())result.cooldown.put(key,times.getLong(key));
        return result;
    }
    public CompoundTag save(CompoundTag tag,HolderLookup.Provider lookup){
        var list=new ListTag();
        doors.forEach((p,s)->{
            var entry=new CompoundTag();entry.putLong("pos",p.asLong());entry.putString("id",s.id);
            entry.putInt("charges",s.charges);list.add(entry);
        });
        tag.put("doors",list);
        var times=new CompoundTag();cooldown.forEach(times::putLong);tag.put("great",times);
        return tag;
    }
    public static void place(ServerLevel w,BlockPos p,ItemStack item,LivingEntity owner){
        String id=Gear.sign(item);
        if(owner==null||id.isEmpty()||Gear.charges(item)<1||!spells.containsKey(id)||Effects.high.contains(id)||
            !rules.allowed(owner,p,null)||!(w.getBlockState(p).getBlock() instanceof DoorBlock))return;
        var data=get(w);data.doors.put(p.immutable(),new Seal(id,Gear.charges(item)));data.setDirty();
    }
    public static void remove(ServerLevel w,BlockPos p){
        var data=get(w);if(data.doors.remove(p)!=null)data.setDirty();
    }
    static BlockPos base(ServerLevel w,BlockPos p){
        var state=w.getBlockState(p);
        if(!(state.getBlock() instanceof DoorBlock))return null;
        return state.getValue(DoorBlock.HALF)==DoubleBlockHalf.UPPER?p.below():p;
    }
    static boolean ready(ServerLevel w,LivingEntity e,BlockPos pos,String id){
        if(!w.hasChunkAt(pos)||!pos.equals(base(w,pos))||!rules.allowed(e,pos,null)||
            !e.getMainHandItem().is(Gear.items.get("breech"))||e.distanceToSqr(pos.getCenter())>25)return false;
        var seal=get(w).doors.get(pos);
        return seal!=null&&seal.charges>0&&seal.id.equals(id)&&!Effects.high.contains(id);
    }
    static void spend(ServerLevel w,BlockPos pos){
        var data=get(w);
        data.doors.computeIfPresent(pos,(k,s)->s.charges<=1?null:new Seal(s.id,s.charges-1));
        data.setDirty();
    }
}
