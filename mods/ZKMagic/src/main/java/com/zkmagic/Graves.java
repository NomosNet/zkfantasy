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

import net.minecraft.world.level.ChunkPos;
final class Graves {
    record Grave(Vec3 pos,long expires,EntityType<?> type){}
    static final Map<ServerLevel,Map<ChunkPos,Deque<Grave>>> worlds=new HashMap<>();
    static void reset(){worlds.clear();}
    static void death(LivingEntity e){
        if(!(e.level() instanceof ServerLevel w)||e.getTags().contains("zkprop")||e.getTags().contains("zkSummon"))return;
        for(var m:List.copyOf(Combat.marks))if(m.e==e&&m.id.equals("knell")&&m.x.valid(m.x.c))
            for(var a:m.x.near(e.position(),m.x.r))if(school(a)==UNDEAD&&Cast.ally(m.x.c,a))a.heal(m.left);
        if(!rules.unit(e))return;
        var q=worlds.computeIfAbsent(w,k->new HashMap<>()).computeIfAbsent(e.chunkPosition(),k->new ArrayDeque<>());
        if(q.size()>=Settings.number("corpseLimit"))q.removeFirst();
        q.addLast(new Grave(e.position(),w.getGameTime()+Settings.number("corpseTicks"),e.getType()));
    }
    static void tick(){
        worlds.forEach((w,map)->{if(w.getGameTime()%100==0)map.values().removeIf(q->{
            q.removeIf(g->g.expires<=w.getGameTime());return q.isEmpty();});});
    }
    static List<Grave> near(LivingEntity e,int r){
        var list=new ArrayList<Grave>();var map=worlds.get(e.level());if(map==null)return list;
        int n=(r+15)/16;var origin=e.chunkPosition();
        for(int i=-n;i<=n;i++)for(int j=-n;j<=n;j++){
            var q=map.get(new ChunkPos(origin.x+i,origin.z+j));if(q==null)continue;
            for(var g:q)if(g.expires>Casting.now(e)&&e.distanceToSqr(g.pos)<=r*r&&e.level().hasChunkAt(BlockPos.containing(g.pos))
                &&rules.allowed(e,BlockPos.containing(g.pos),null))list.add(g);
        }
        list.sort(Comparator.comparingDouble(g->e.distanceToSqr(g.pos)));return list;
    }
    static Vec3 closest(Cast x){var l=near(x.c,x.range);return l.isEmpty()?null:l.getFirst().pos;}
    static List<Vec3> take(Cast x,int count,boolean unit){
        List<Vec3> result=new ArrayList<>();
        for(var g:near(x.c,x.range)){
            if(unit&&g.type==EntityType.PLAYER)continue;
            if((x.id.equals("watch")||unit)&&!rules.canSummon(x.c,result.size()+1))break;
            worlds.get(x.w).get(new ChunkPos(BlockPos.containing(g.pos))).remove(g);
            result.add(g.pos);if(result.size()==count)break;
        }
        return result;
    }
}
