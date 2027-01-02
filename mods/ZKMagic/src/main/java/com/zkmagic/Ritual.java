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
final class Ritual {
    static final List<Ritual> circles=new ArrayList<>();
    WorldMagic kingdomData(){return WorldMagic.get(x.w.getServer().overworld());}
    static final List<Cast> zones=new ArrayList<>();
    final ServerPlayer lead;
    final School race;
    final BlockPos altar;
    final List<LivingEntity> group=new ArrayList<>();
    final Map<LivingEntity,Vec3> places=new HashMap<>();
    final Set<LivingEntity> held=new HashSet<>();
    final String[] formulas;
    final Cast x;
    final boolean great;
    final int cost,time;
    int age;
    boolean started;
    Ritual(ServerPlayer p,boolean high){
        lead=p;race=school(p);great=high;altar=p.blockPosition().below();
        cost=great?40:15;time=great?400:200;
        formulas=great?new String[]{"15868","351","462","12","21"}:new String[]{"121","11","22"};
        String id=switch(race){
            case HUMAN->"liturgy";case ELF->"dust";case DEMON->"fineprint";case UNDEAD->"order";
            case ATLANTEAN->"mist";case BEASTFOLK->"hunt";default->"wedge";
        };
        int duration=switch(race){case HUMAN->600;case DEMON->300;case UNDEAD,ATLANTEAN->500;case BEASTFOLK->400;default->240;};
        int r=switch(race){case ELF->10;case ATLANTEAN->16;case DEMON,ORC->8;default->12;};
        var a=spells.get(id);
        var target=race==BEASTFOLK?Casting.aim(p,a,32):p;
        x=new Cast(p,target,id,new Balance(cost,time,18000,race==BEASTFOLK?20:4,duration,32,r));
    }
    static boolean busy(LivingEntity e){return circles.stream().anyMatch(r->r.group.contains(e));}
    static void reset(){circles.clear();zones.clear();}
    static boolean begin(ServerPlayer p,boolean high){
        if(school(p)==null||school(p)==DWARF||busy(p)||!p.level().getBlockState(p.blockPosition().below()).is(Blocks.LODESTONE))return false;
        var r=new Ritual(p,high);
        if(!r.join(p))return false;
        circles.add(r);return true;
    }
    static boolean enroll(LivingEntity p){
        if(busy(p))return false;
        for(var r:circles)if(r.join(p))return true;
        return false;
    }
    boolean join(LivingEntity e){
        if(Gear.mage(e)&&!Casting.focus(e))return false;
        if(started||school(e)!=race||!x.valid(e)||e.distanceToSqr(altar.getCenter())>25||!(e instanceof ServerPlayer)&&group.size()<(great?3:2))return false;
        var s=Casting.state(e);
        if(s.active!=null||s.opened>=0||!s.knows(formulas[group.size()])&&e instanceof ServerPlayer||
            s.spark<cost||s.cooldown.getOrDefault("ritual",0L)>Casting.now(e))return false;
        group.add(e);places.put(e,e.position());
        if(group.size()==formulas.length){
            if(!legal()){group.remove(e);return false;}
            for(int i=0;i<group.size();i++){
                var a=group.get(i);var state=Casting.state(a);
                if(state.spark<cost||state.active!=null||state.opened>=0||
                    a instanceof ServerPlayer&&!state.knows(formulas[i])){group.remove(e);return false;}
            }
            started=true;age=0;
            for(var a:group){
                var state=Casting.state(a);state.spark-=cost;state.save(a);
                Casting.hint(a,"formula",formulas[group.indexOf(a)]);
                if(!(a instanceof ServerPlayer))held.add(a);
            }
            x.sound(x.point,SoundEvents.RAID_HORN.value());
        }
        return true;
    }
    static boolean input(ServerPlayer p,String text){
        for(var r:List.copyOf(circles))if(r.group.contains(p)){
            if(!r.started)return true;
            String seq=r.formulas[r.group.indexOf(p)];
            if(text.equals("open")){
                ServerPlayNetworking.send(p,new Wire(r.race+";"+Casting.state(p).spark+";"+Casting.state(p).mask+";"+seq+":formula:0:0:"+r.time));
            }else if(text.startsWith("+")&&seq.startsWith(text.substring(1))&&r.age<=r.time/2){
                if(text.equals("+"+seq))r.held.add(p);
            }else r.finish(false,false);
            return true;
        }
        return false;
    }
    static void breakCircle(LivingEntity e){
        for(var r:List.copyOf(circles))if(r.group.contains(e))r.finish(false,false);
    }
    boolean legal(){
        if(!x.allowed(x.point)||!rules.allowed(lead,altar,null))return false;
        if(!great)return true;
        if(!x.clear(lead.getEyePosition(),x.point.add(0,.1,0))&&x.t==lead&&x.point!=x.start)return false;
        if(kingdomData().cooldown.getOrDefault(rules.kingdom(lead),0L)>Casting.now(lead)||zones.stream().anyMatch(z->overlap(z,x))||
            Timeline.jobs.stream().anyMatch(j->Effects.high.contains(j.x.id)&&overlap(j.x,x)))return false;
        return switch(race){
            case ELF->x.w.isNight()&&x.w.canSeeSky(BlockPos.containing(x.point));
            case ORC->x.w.canSeeSky(altar.above());
            case ATLANTEAN->x.water()!=null;
            case BEASTFOLK->x.t!=lead&&x.valid(x.t)&&x.foe(x.t)&&lead.hasLineOfSight(x.t)&&lead.distanceTo(x.t)<=32;
            default->true;
        };
    }
    static boolean overlap(Cast a,Cast b){
        if(a.w!=b.w)return false;
        for(int k=0;k<2;k++){
            double u=k==0?a.point.x:a.point.z,v=k==0?b.point.x:b.point.z;
            if(floor((u+a.r)/16)<floor((v-b.r)/16)||floor((v+b.r)/16)<floor((u-a.r)/16))return false;
        }
        return true;
    }
    static void tick(){
        for(var r:List.copyOf(circles)){
            r.age++;
            if(!r.x.w.hasChunkAt(r.altar)||!r.x.w.getBlockState(r.altar).is(Blocks.LODESTONE)||
                r.group.stream().anyMatch(e->!r.x.valid(e)||Gear.mage(e)&&!Casting.focus(e)||school(e)!=r.race||e.distanceToSqr(r.places.get(e))>1)){
                r.finish(false,false);continue;
            }
            if(!r.started){if(r.age>600)r.finish(false,false);continue;}
            if(r.age%10==0){
                for(var e:r.group)r.x.line(e.getEyePosition(),r.altar.getCenter());
                r.x.ring(r.x.point,r.x.r);
            }
            if(r.held.stream().anyMatch(a->a instanceof ServerPlayer&&!Casting.focus(a))||r.age>r.time/2&&!r.held.containsAll(r.group))r.finish(false,false);
            else if(r.age>=r.time)r.finish(r.legal(),true);
        }
    }
    void finish(boolean ok,boolean complete){
        if(!circles.remove(this)||!started)return;
        for(var e:group){
            if(school(e)!=race)continue;
            var s=Casting.state(e);
            if(!ok){
                s.spark=min(Settings.number(race+"_cap"),s.spark+cost-(complete?0:5));
                if(!complete)s.cooldown.put("ritual",Casting.now(e)+1200);
            }else if(!great&&e instanceof ServerPlayer)s.mask|=128;
            s.save(e);
            if(e instanceof ServerPlayer p)ServerPlayNetworking.send(p,new Wire("close"));
        }
        if(!ok||!great)return;
        kingdomData().cooldown.put(rules.kingdom(lead),Casting.now(lead)+18000);kingdomData().setDirty();zones.add(x);
        x.run(x.duration,10,i->{
            x.ring(x.point,x.r);
            switch(race){
                case HUMAN->{for(var e:x.near(x.start,x.r))if(Cast.ally(lead,e))Combat.mark(x,e,"dome",12);}
                case ELF->{if(i%40==10){
                    var p=x.point.add(x.w.random.nextDouble()*12-6,0,x.w.random.nextDouble()*12-6);
                    x.ring(p,2);x.later(40,()->{if(x.allowed(p)&&x.w.canSeeSky(BlockPos.containing(p)))Elf.strike(x,p,2);});
                }}
                case DEMON->{
                    var a=x.point.add(x.side.scale(x.r));var b=x.point.subtract(x.side.scale(x.r));x.line(a,b);
                    for(var e:x.near(x.point,x.r))if(!e.isInWater()&&Cast.distance(e.position(),a,b)<1&&x.first(e))x.hit(e,x.power);
                }
                case UNDEAD->{if(i==10)for(var p:Graves.take(x,6,true))Undead.guard(x,p,x.duration);}
                case ATLANTEAN->{for(var e:x.near(x.point,x.r))x.status(e,MobEffects.BLINDNESS,30);}
                case BEASTFOLK->{if(!x.valid(x.t)||x.t.isInWater())return false;
                    for(var e:x.near(x.start,x.r))if(x.friend(e))Beastfolk.speed(x,e,x.t);}
                case ORC->{if(i%80==0)for(var e:x.near(x.point,x.r))Casting.interrupt(e);}
                default->throw new IllegalStateException();
            }
            return true;
        },()->zones.remove(x));
    }
}
