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

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import static com.zkmagic.Effects.Aim.*;
final class Casting {
    static final Map<LivingEntity,State> states=new HashMap<>();
    static final String PREFIX="zkstate:";
    static class State {
        School race;
        int spark,mask=3;
        long opened=-1,release,combat,debt,hit,attack;
        String saved="";
        final Set<String> book=new LinkedHashSet<>(),ready=new LinkedHashSet<>();
        final Map<String,Long> cooldown=new HashMap<>();
        Cast active;
        boolean test,sealed,operatorMode;
        BlockPos door;
        Vec3 facing;
        State(School race){
            this.race=race;spark=Settings.number(race+"_cap");
            for(var s:spells.values())if(s.school()==race){book.add(s.id());ready.add(s.id());break;}
        }
        boolean knows(String recipe){return recipe.chars().allMatch(ch->(mask&(1<<(ch-'1')))!=0);}
        boolean allowed(ServerPlayer player,Spell spell){return prepared(spell)||operatorMode&&player.hasPermissions(2)&&knows(spell.recipe());}
        boolean prepared(Spell spell){return knows(spell.recipe()) && ready.contains(spell.id());}
        void prepare(String id){
            if(!book.contains(id))return;
            if(Effects.high.contains(id))ready.removeIf(Effects.high::contains);
            ready.remove(id);
            if(ready.size()>=3)ready.remove(ready.iterator().next());
            ready.add(id);
        }
        String encode(){
            StringBuilder v=new StringBuilder(PREFIX+race+":"+spark+":"+mask+":"+combat+":"+debt+":"+String.join(",",book)+":"+String.join(",",ready));
            cooldown.forEach((k,t)->v.append(":").append(k).append("=").append(t));
            return v.toString();
        }
        void decode(String tag){
            String[] a=tag.split(":",-1);
            if(!race.name().equals(a[1])){spark=0;return;}
            spark=Integer.parseInt(a[2]);mask=Integer.parseInt(a[3]);combat=Long.parseLong(a[4]);debt=Long.parseLong(a[5]);
            book.addAll(Arrays.asList(a[6].split(",")));ready.clear();ready.addAll(Arrays.asList(a[7].split(",")));
            for(int i=8;i<a.length;i++){var kv=a[i].split("=");cooldown.put(kv[0],Long.parseLong(kv[1]));}
        }
        void save(LivingEntity e){
            String next=encode();if(next.equals(saved))return;
            e.removeTag(saved); if(e.addTag(next))saved=next;
        }
    }
    static Cast context(LivingEntity c,LivingEntity t,String id,Balance b){
        var s=states.get(c);
        return s!=null&&s.active!=null&&s.active.id.equals(id)?s.active:new Cast(c,t,id,b);
    }
    static long now(Entity e){return e.level().getGameTime();}
    static State state(LivingEntity e){
        var s=states.get(e);
        if(s==null || s.race!=school(e)){
            s=new State(school(e));
            for(var tag:e.getTags())if(tag.startsWith(PREFIX)){s.saved=tag;s.decode(tag);break;}
            states.put(e,s);s.save(e);
        }
        return s;
    }
    static void hint(LivingEntity e,String key,Object...args){
        if(e instanceof ServerPlayer p)p.displayClientMessage(Component.translatable("zk."+key,args),true);
    }
    static boolean focus(LivingEntity e){return Gear.pair(e,school(e));}
    static boolean study(ServerPlayer p){return p.level().getBlockState(p.blockPosition().below()).is(Blocks.ENCHANTING_TABLE) && state(p).combat<=now(p);}
    static void input(ServerPlayer p,String text){
        if(!p.isAlive()||p.isSpectator()||school(p)==null||school(p)==DWARF||!focus(p))return;
        if(Ritual.input(p,text))return;
        var s=state(p);long n=now(p);
        if(s.active!=null || Combat.has(p,"ancestor")||Combat.has(p,"root"))return;
        if(text.equals("open")){
            if(s.opened>=0)return;
            s.opened=n;s.facing=p.getLookAngle();
            Visual.send(p,s.race,Visual.Stage.OPEN,null,201,null);
            var menu=new StringBuilder(s.race+";"+s.spark+";"+s.mask);
            for(var a:spells.values())if(a.school()==s.race && (study(p)?s.knows(a.recipe()):s.allowed(p,a))){
                var b=Settings.values.get(a.id());
                menu.append(";").append(a.recipe()).append(":").append(a.id()).append(":").append(b.cost())
                    .append(":").append(max(0,s.cooldown.getOrDefault(a.id(),0L)-n)).append(":").append(b.castTicks());
            }
            ServerPlayNetworking.send(p,new Wire(menu.toString()));return;
        }
        if(s.opened<0)return;
        long elapsed=n-s.opened;s.opened=-1;
        Visual.cancel(p,s.race);
        if(text.isEmpty())return;
        for(var a:spells.values())if(a.school()==s.race && a.recipe().equals(text)&&s.knows(text)){
            if(study(p)){s.book.add(a.id());s.prepare(a.id());s.save(p);hint(p,"learn",Component.translatable("zk."+a.id()));return;}
            if(!start(p,a,null,elapsed,false))hint(p,"invalid");
            return;
        }
        hint(p,"error");
    }
    static LivingEntity aim(LivingEntity c,Spell a,int range){
        var type=Effects.aims.get(a.id());
        if(type==SELF||type==POINT||type==STONE||type==NODE||type==GRAVE)return c;
        var eye=c.getEyePosition();var ray=c.getLookAngle().scale(range);
        var hit=ProjectileUtil.getEntityHitResult(c,eye,eye.add(ray),c.getBoundingBox().expandTowards(ray).inflate(1),
            e->e instanceof LivingEntity l && e.isPickable() && !e.isSpectator() && (type!=RAY||!Cast.ally(c,l)),range*range);
        return hit==null?c:(LivingEntity)hit.getEntity();
    }
    static boolean valid(Cast x,State s){
        var e=x.c;var t=x.t;var id=x.id;var a=Effects.aims.get(id);
        if(Gear.mage(e)&&!focus(e))return false;
        if(x.w!=e.level()||!x.valid(e)||!x.valid(t)||school(e)!=x.school||e.distanceTo(t)>x.range||
            (e!=t&&!e.hasLineOfSight(t))||Combat.has(e,"root")||Combat.has(e,"ancestor")||Ritual.busy(e))return false;
        // A point sampled when a free shot began may be behind cover by the time the caster turns.
        if((!x.freeAim||now(e)>=s.release)&&(!x.allowed(x.point)||x.point.distanceTo(e.getEyePosition())>x.range+2))return false;
        if(x.id.equals("breech")&&e instanceof ServerPlayer && s.combat>now(e))return false;
        if(e instanceof ServerPlayer && !s.test && !s.sealed && x.school!=DWARF && !focus(e))return false;
        if(e instanceof ServerPlayer player&&!s.test&&!s.sealed&&s.race!=DWARF&&!s.allowed(player,spells.get(id)))return false;
        if(s.sealed&&!(s.door==null?Gear.sealed(e,id):WorldMagic.ready(x.w,e,s.door,id)))return false;
        if(x.school==DWARF && !Gear.ready(e,id))return false;
        if(a==ALLY&&!x.friend(t)||a==FOE&&!x.freeAim&&!x.foe(t)||a==ANY&&e==t)return false;
        if(a==STONE&&(!x.w.hasChunkAt(x.block)||!x.w.getBlockState(x.block).is(net.minecraft.tags.BlockTags.BASE_STONE_OVERWORLD)))return false;
        if((a==POINT||a==STONE||a==RAY&&e==t&&!x.freeAim) && !x.clear(e.getEyePosition(),x.point))return false;
        if(x.school==DEMON && (e.isInWater()||id.equals("loan")&&s.debt>0))return false;
        if(id.equals("wedge")&&!x.w.canSeeSky(e.blockPosition()))return false;
        if(id.equals("hands")&&(t.getHealth()>=t.getMaxHealth()||school(t)==DEMON||school(t)==UNDEAD))return false;
        return !Effects.high.contains(id)||Ritual.zones.stream().noneMatch(z->Ritual.overlap(x,z))&&Timeline.jobs.stream().noneMatch(j->j.x.w==x.w && Effects.high.contains(j.x.id)&&
            new net.minecraft.world.level.ChunkPos(BlockPos.containing(x.point)).equals(new net.minecraft.world.level.ChunkPos(BlockPos.containing(j.x.point))));
    }
    static boolean start(LivingEntity e,Spell a,LivingEntity t,long elapsed,boolean test){
        return start(e,a,t,elapsed,test,null);
    }
    static boolean start(LivingEntity e,Spell a,LivingEntity t,long elapsed,boolean test,BlockPos door){
        if(a==null||school(e)!=a.school()||!e.isAlive()||e.isRemoved())return false;
        var s=state(e);long n=now(e);var b=Settings.values.get(a.id());
        if(s.active!=null||s.opened>=0||Combat.has(e,"liturgy")||Combat.has(e,"hands")||s.cooldown.getOrDefault(a.id(),0L)>n)return false;
        s.test=test;s.sealed=elapsed==-1;s.door=door;
        if(s.sealed)b=new Balance(0,Settings.number("sealTicks"),b.cooldownTicks(),b.power()*Settings.number("sealPercent")/100,max(1,b.durationTicks()*Settings.number("sealPercent")/100),b.range(),b.radius());
        if(s.spark<b.cost()||e instanceof ServerPlayer player&&!test&&!s.sealed&&s.race!=DWARF&&!s.allowed(player,a))return false;
        boolean free=t==null&&Shots.directed(a.id());
        if(t==null)t=free?e:aim(e,a,b.range());
        if(Effects.aims.get(a.id())==SELF || Effects.aims.get(a.id())==GRAVE)t=e;
        var x=new Cast(e,t,a.id(),b);
        x.freeAim=free;
        if(!valid(x,s)||a.id().equals("hands")&&reserved(t))return false;
        s.active=x;s.spark-=b.cost();s.save(e);
        boolean high=Effects.high.contains(a.id());
        s.release=n+max(high?40:1,b.castTicks()-max(0,elapsed));
        Visual.send(e,x.school,Visual.Stage.CHARGE,x,(int)(s.release-n),null);
        Fx.magePose(e,101);
        x.sound(x.point,high?SoundEvents.RAID_HORN.value():SoundEvents.ENCHANTMENT_TABLE_USE);
        hint(e,a.id());return true;
    }
    static boolean reserved(LivingEntity t){return states.values().stream().anyMatch(v->v.active!=null&&v.active.t==t&&v.active.id.equals("hands"));}
    static void interrupt(LivingEntity e){
        Ritual.breakCircle(e);
        var s=states.get(e);if(s==null)return;
        s.hit++;
        if(s.active==null&&s.opened<0)return;
        Visual.cancel(e,s.race);
        Fx.magePose(e,103);
        s.active=null;s.opened=-1;
        e.level().playSound(null,e.blockPosition(),SoundEvents.FIRE_EXTINGUISH,SoundSource.PLAYERS);
        hint(e,"interrupt");
        if(e instanceof ServerPlayer p)ServerPlayNetworking.send(p,new Wire("close"));
    }
    static void reset(){Timeline.reset();states.clear();Combat.reset();Graves.reset();Ritual.reset();}
    static void tick(){
        Timeline.tick();Combat.tick();Graves.tick();Ritual.tick();
        for(var e:List.copyOf(states.keySet())){
            if(!e.isAlive()||e.isRemoved()||school(e)==null){states.remove(e);continue;}
            var s=state(e);long n=now(e);
            Gear.updateBook(e,s);
            if(s.debt>0&&n>=s.debt){s.spark=max(0,s.spark-Settings.number("debt"));s.debt=0;s.save(e);}
            if(n%20==0){
                s.cooldown.values().removeIf(t->t<=n);
                int regen=s.combat>n?Settings.number(s.race+"_combat"):Settings.number(s.race+"_regen");
                if(s.race==ATLANTEAN&&e.isInWater())regen=Settings.number("waterRegen");
                if(s.race==UNDEAD&&Graves.near(e,8).size()>0)regen=Settings.number("corpseRegen");
                s.spark=min(Settings.number(s.race+"_cap"),s.spark+regen);s.save(e);
            }
            if(s.opened>=0 && (n-s.opened>200||!focus(e)||s.facing.dot(e.getLookAngle())<.99))interrupt(e);
            if((s.opened>=0||s.active!=null)&&n%6==0){
                Fx.ring((ServerLevel)e.level(),s.race,e.position(),.6+(n%20)*.035);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,8,1,false,false));
            }
            var x=s.active;if(x==null)continue;
            if(x.freeAim&&n>=s.release){
                // Take the final direction after charge, never lock the entity under the initial cursor.
                var hit=Shots.RAYS.contains(x.id)?Shots.rayTarget(x):null;
                x=new Cast(e,hit==null?e:hit,x.id,x.b);
                x.freeAim=hit==null;
                s.active=x;
            }
            if(!valid(x,s)){
                Visual.cancel(e,s.race);
                Fx.magePose(e,103);
                s.active=null;s.spark=min(Settings.number(s.race+"_cap"),s.spark+x.b.cost());s.save(e);hint(e,"invalid");continue;
            }
            if(n%6==0){
                switch(x.id){
                    case "wedge"->{for(int k=1;k<=3;k++)x.ring(x.start.add(x.dir.scale(x.range*k/3.0)),x.r);}
                    case "wave"->x.line(x.start,x.start.add(x.dir.scale(x.range)));
                    case "hunter"->{for(var node:Elf.owned(x))x.ring(node.pos(),1);}
                    case "bastion"->x.line(x.point.add(x.side.scale(x.r)),x.point.subtract(x.side.scale(x.r)));
                    default->{if(!Shots.directed(x.id))x.ring(x.point,x.r);}
                }
                Fx.charge(x,n);
                if(e instanceof ServerPlayer p){
                    int done=clamp(10-(int)((s.release-n)*10/x.b.castTicks()),0,10);
                    p.displayClientMessage(Component.translatable("zk."+x.id).append(" "+"◆".repeat(done)+"◇".repeat(10-done)),true);
                }
            }
            if(n<s.release)continue;
            var origin=Visual.origin(x);
            boolean ok;
            if(x.freeAim&&Shots.RAYS.contains(x.id)&&!x.id.equals("polar")){
                x.line(e.getEyePosition(),x.point);
                ok=true;
            }else ok=spells.get(x.id).effect().apply(e,x.t,x.b);
            s.active=null;
            if(ok){
                if(s.door!=null)WorldMagic.spend(x.w,s.door);
                else if(s.race==DWARF||s.sealed)Gear.spend(e,s.sealed);
                s.cooldown.put(x.id,n+x.b.cooldownTicks());Fx.release(x);
                int life=switch(x.id){
                    case "falling" -> 48;
                    case "orbit" -> x.duration;
                    case "rhythm","wedge" -> 60;
                    default -> clamp(x.duration,20,120);
                };
                if(Shots.BOLTS.contains(x.id))Visual.cancel(e,x.school);
                else Visual.send(e,x.school,Visual.Stage.RELEASE,x,Shots.RAYS.contains(x.id)?12:life,origin);
            }else{Fx.magePose(e,103);Visual.cancel(e,s.race);s.spark=min(Settings.number(s.race+"_cap"),s.spark+x.b.cost());hint(e,"invalid");}
            s.save(e);
        }
    }
}
