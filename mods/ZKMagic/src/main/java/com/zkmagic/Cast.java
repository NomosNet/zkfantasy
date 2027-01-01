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

import java.util.function.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.resources.ResourceLocation;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.*;

final class Cast {
    final LivingEntity c,t;
    final ServerLevel w;
    final String id;
    boolean freeAim;
    final Balance b;
    final School school;
    final Vec3 start,dir,side,point;
    final BlockPos block;
    final int duration,range;
    final double r;
    final float power;
    final Map<UUID,Vec3> movement=new HashMap<>();
    final Set<UUID> seen=new HashSet<>();
    Cast(LivingEntity c,LivingEntity t,String id,Balance b){
        this.c=c; this.t=t; this.id=id; this.b=b;
        w=(ServerLevel)c.level(); school=spells.get(id).school();
        start=c.position(); duration=b.durationTicks(); range=b.range(); power=b.power(); r=b.radius();
        Vec3 aim=c==t?c.getLookAngle():t.getEyePosition().subtract(c.getEyePosition()).normalize();
        dir=new Vec3(aim.x,0,aim.z).normalize(); side=new Vec3(-dir.z,0,dir.x);
        var hit=c.pick(range,1,false);
        block=((BlockHitResult)hit).getBlockPos();
        point=c!=t?t.position():Effects.aims.get(id)==Effects.Aim.SELF?start:hit.getLocation().subtract(aim.scale(.05));
    }
    static boolean ally(LivingEntity a,LivingEntity b){
        if(a instanceof TamableAnimal pet && pet.getOwner()!=null)a=pet.getOwner();
        if(b instanceof TamableAnimal pet && pet.getOwner()!=null)b=pet.getOwner();
        return a==b || rules.allies(a,b);
    }
    boolean valid(LivingEntity e){
        return e!=null && e.isAlive() && !e.isRemoved() && !e.isSpectator() && e.level()==w &&
            rules.allowed(c,e.blockPosition(),e);
    }
    boolean allowed(Vec3 p){return w.hasChunkAt(BlockPos.containing(p)) && rules.allowed(c,BlockPos.containing(p),null);}
    boolean clear(Vec3 from,Vec3 to){
        return allowed(to) && w.clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,c)).getType()==HitResult.Type.MISS;
    }
    List<LivingEntity> near(Vec3 p,double radius){
        if(!allowed(p))return List.of();
        var list=w.getEntitiesOfClass(LivingEntity.class,new AABB(p,p).inflate(radius),
            e->valid(e) && !(e instanceof net.minecraft.world.entity.decoration.ArmorStand) &&
            e.getBoundingBox().distanceToSqr(p)<=radius*radius);
        list.sort(Comparator.comparingDouble(e->e.distanceToSqr(p)));
        return list;
    }
    boolean friend(LivingEntity e){return ally(c,e) && c.hasLineOfSight(e);}
    boolean foe(LivingEntity e){return !ally(c,e);}
    boolean first(LivingEntity e){return seen.add(e.getUUID());}
    Vec3 mid(Entity e){return e.position().add(0,e.getBbHeight()*.5,0);}
    boolean engine(String name,float value){
        var entry=net.spell_engine.api.spell.registry.SpellRegistry.from(w).getHolder(ResourceLocation.fromNamespaceAndPath("zkmagic",name));
        if(entry.isEmpty())return false;
        var spell=entry.get();
        var result=new net.spell_power.api.SpellPower.Result(spell.value().school,value,0,1);
        return net.spell_engine.internals.impact.SpellImpacts.performImpacts(w,c,t,t,spell,spell.value().impacts,
            new net.spell_engine.internals.SpellExecution.ImpactContext().power(result));
    }
    void hit(LivingEntity e,double amount){
        if(!valid(e))return;
        if(school!=DWARF && school(e)==DWARF)amount*=Settings.value("dwarfPercent")/100;
        if(school==DEMON && (c.isInWaterRainOrBubble() || e.isInWaterRainOrBubble()))amount*=Settings.value("wetFirePercent")/100;
        if((school==DEMON || school==DWARF) && school(e)==UNDEAD)amount*=Settings.value("undeadPercent")/100;
        if(school==ORC && !w.canSeeSky(e.blockPosition()))amount*=Settings.value("roofPercent")/100;
        if(!(id.equals("polar")&&e==t&&engine("star",(float)amount)))e.hurt(school==DWARF?c.damageSources().mobAttack(c):c.damageSources().indirectMagic(c,c),(float)amount);
        Fx.burst(w,school,mid(e)); sound(e.position(),SoundEvents.AMETHYST_BLOCK_HIT);
    }
    void status(LivingEntity e,Holder<MobEffect> effect,int ticks){
        if(effect.value().getCategory()==MobEffectCategory.HARMFUL && school!=DWARF && school(e)==DWARF)ticks=max(1,ticks*Settings.number("dwarfPercent")/100);
        e.addEffect(new MobEffectInstance(effect,ticks,0,false,false,true),c);
    }
    void attribute(LivingEntity e,Holder<Attribute> key,double value,int ticks){
        var a=e.getAttribute(key); if(a==null)return;
        var name=ResourceLocation.fromNamespaceAndPath("zkmagic",id);
        var mod=new AttributeModifier(name,value,key==Attributes.MOVEMENT_SPEED?ADD_MULTIPLIED_BASE:ADD_VALUE);
        a.removeModifier(name); a.addTransientModifier(mod);
        run(ticks,1,i->valid(e),()->{if(a.getModifier(name)==mod)a.removeModifier(name);});
    }
    void move(LivingEntity e,Vec3 delta){
        if(!valid(e))return;
        int n=(int)ceil(delta.length()*4);
        Vec3 dest=e.position();
        for(int i=1;i<=n;i++){
            Vec3 p=e.position().add(delta.scale((double)i/n));
            if(!allowed(p)||!w.getWorldBorder().isWithinBounds(BlockPos.containing(p))||
                !w.noCollision(e,e.getBoundingBox().move(p.subtract(e.position()))))break;
            dest=p;
        }
        e.teleportTo(dest.x,dest.y,dest.z);
    }
    void push(LivingEntity e,Vec3 from,double d){
        move(e,e.position().subtract(from).multiply(1,0,1).normalize().scale(d));
    }
    void sound(Vec3 p,SoundEvent s){w.playSound(null,BlockPos.containing(p),s,SoundSource.PLAYERS,1,1);}
    void line(Vec3 a,Vec3 b){
        if(Shots.RAYS.contains(id))Fx.flight(this,a,b,0);
        else Fx.line(w,school,a,b);
    }
    void ring(Vec3 p,double radius){Fx.ring(w,school,p,radius);}
    void run(int ticks,int step,IntPredicate fn,Runnable end){Timeline.add(this,ticks,step,fn,end);}
    boolean run(int step,IntPredicate fn){run(duration,step,fn,()->{});return true;}
    void later(int ticks,Runnable action){run(ticks,1,i->{if(i==ticks)action.run();return true;},()->{});}
    boolean zone(int step,Consumer<LivingEntity> effect){
        return run(step,i->{if(!allowed(point))return false;
            ring(point,r); near(point,r).forEach(effect); return true;});
    }
    static double distance(Vec3 p,Vec3 a,Vec3 b){
        var d=b.subtract(a);
        return p.distanceTo(a.add(d.scale(clamp(p.subtract(a).dot(d)/max(.0001,d.lengthSqr()),0,1))));
    }
    BlockPos find(Vec3 center,int radius,Predicate<BlockPos> pred){
        var origin=BlockPos.containing(center);
        for(var p:BlockPos.withinManhattan(origin,radius,radius,radius))
            if(p.distSqr(origin)<=radius*radius && w.hasChunkAt(p) && pred.test(p))return p.immutable();
        return null;
    }
    BlockPos water(){return water(false);}
    BlockPos water(boolean shore){
        int radius=Settings.number("stormDistance");
        var origin=c.blockPosition();BlockPos best=null;double closest=radius*radius+1;
        for(var p:BlockPos.withinManhattan(origin,radius,radius,radius)){
            double d=p.distSqr(origin);
            if(d>radius*radius||d>=closest||!w.hasChunkAt(p))continue;
            if(w.isWaterAt(p)&&!w.isWaterAt(p.above())&&allowed(p.getCenter())){
                if(shore){
                    boolean edge=false;
                    for(var direction:Direction.Plane.HORIZONTAL){
                        var q=p.relative(direction);
                        if(w.hasChunkAt(q)&&!w.isWaterAt(q)&&w.getBlockState(q).isSolid()){edge=true;break;}
                    }
                    if(!edge)continue;
                }
                best=p.immutable();closest=d;
                if(d<=1)break;
            }
        }
        return best;
    }
}
