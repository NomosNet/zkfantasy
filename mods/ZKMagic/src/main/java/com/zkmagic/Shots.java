package com.zkmagic;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import java.util.Set;

final class Shots {
    static final Set<String> BOLTS=Set.of("ember","chill","harpoon");
    static final Set<String> RAYS=Set.of("polar","crack","fork");
    static boolean directed(String id){return BOLTS.contains(id)||RAYS.contains(id);}
    record Contact(Vec3 pos,LivingEntity target,boolean blocked) {}

    // Clip the whole step, including the first few centimetres in front of the caster.
    static Contact trace(Cast x,Vec3 from,Vec3 to){
        var block=x.w.clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,x.c));
        Vec3 end=block.getLocation();
        boolean wall=block.getType()!=HitResult.Type.MISS;
        double best=from.distanceToSqr(end);
        LivingEntity hit=null;
        Vec3 point=end;
        for(var e:x.w.getEntitiesOfClass(LivingEntity.class,new AABB(from,end).inflate(.3),
                e->e!=x.c&&e.isPickable()&&!(e instanceof ArmorStand)&&!x.seen.contains(e.getUUID())
                    &&x.valid(e)&&x.foe(e))){
            var box=e.getBoundingBox().inflate(.12);
            Vec3 p=box.contains(from)?from:box.clip(from,end).orElse(null);
            if(p==null)continue;
            double d=from.distanceToSqr(p);
            if(d>best||wall&&d==best)continue;
            best=d;hit=e;point=p;
        }
        return new Contact(point,hit,wall&&hit==null);
    }

    static LivingEntity rayTarget(Cast x){
        var from=x.c.getEyePosition();
        return trace(x,from,from.add(x.c.getLookAngle().scale(x.range))).target();
    }

    static boolean launch(Cast x){
        var eye=x.c.getEyePosition();
        var dir=x.t==x.c?x.c.getLookAngle():x.mid(x.t).subtract(eye).normalize();
        flight(x,eye,dir);
        if(x.id.equals("ember")){
            var split=Combat.get(x.c,"signature");
            if(split!=null){
                Combat.marks.remove(split);
                var first=trace(x,eye,eye.add(dir.scale(x.range))).target();
                var center=first==null?x.point:first.position();
                var second=x.near(center,split.x.r).stream().filter(e->e!=first&&x.foe(e)
                    &&x.c.hasLineOfSight(e)&&x.c.distanceTo(e)<=x.range).findFirst();
                flight(x,eye,second.map(e->x.mid(e).subtract(eye).normalize()).orElse(dir.yRot(.14f)));
            }
        }
        return true;
    }

    private static void flight(Cast x,Vec3 eye,Vec3 dir){
        double speed=Settings.value("projectileSpeed");
        int life=(int)Math.ceil(x.range/speed);
        x.run(life,1,tick->{
            var from=eye.add(dir.scale((tick-1)*speed));
            var end=eye.add(dir.scale(Math.min(x.range,tick*speed)));
            if(!x.allowed(from)||!x.allowed(end))return false;
            var hit=trace(x,from,end);
            var p=hit.pos();
            if(!x.allowed(p))return false;
            Fx.flight(x,from,p,tick);
            var victim=hit.target();
            if(victim!=null&&x.first(victim)){
                x.hit(victim,x.power);
                switch(x.id){
                    case "ember" -> Combat.mark(x,victim);
                    case "chill" -> x.status(victim,MobEffects.MOVEMENT_SLOWDOWN,x.duration);
                    case "harpoon" -> x.push(victim,x.start,-Settings.value(victim.isInWater()?"harpoonWet":"harpoonDry"));
                }
            }
            if(victim!=null||hit.blocked()){
                Fx.burst(x.w,x.school,p);
                x.sound(p,x.id.equals("ember")?SoundEvents.FIRECHARGE_USE:SoundEvents.GLASS_BREAK);
                if(Settings.intensity>0)x.w.sendParticles(ParticleTypes.CRIT,p.x,p.y,p.z,
                    (int)(12*Settings.intensity),.16,.16,.16,.15);
                return false;
            }
            return tick<life;
        },()->{});
    }
}
