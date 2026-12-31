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

final class Demon {

    static void bolt(Cast x,LivingEntity t,boolean fire){
        Vec3[] p={x.c.getEyePosition()};
        x.run(x.range+2,1,i->{
            if(!x.valid(t)||x.c.distanceTo(t)>x.range)return false;
            var dest=x.mid(t);double d=p[0].distanceTo(dest);
            var next=p[0].lerp(dest,min(1,Settings.value("projectileSpeed")/max(.01,d)));
            if(!x.clear(p[0],next))return false;
            x.line(p[0],next);p[0]=next;
            if(Settings.intensity>0)x.w.sendParticles(Fx.bolts.get(x.id),next.x,next.y,next.z,1,0,0,0,0);
            if(d>Settings.value("projectileSpeed"))return true;
            x.hit(t,x.power);
            if(fire)Combat.mark(x,t);else x.status(t,MobEffects.MOVEMENT_SLOWDOWN,x.duration);
            return false;
        },()->{});
    }
    static boolean ember(Cast x){
        bolt(x,x.t,true);
        var m=Combat.get(x.c,"signature");
        if(m!=null){
            Combat.marks.remove(m);
            for(var e:x.near(x.point,m.x.r))if(e!=x.t&&x.foe(e)&&x.c.hasLineOfSight(e)&&x.c.distanceTo(e)<=x.range){bolt(x,e,true);break;}
        }
        return true;
    }
    static boolean collect(Cast x){
        var m=Combat.brand(x,x.t);if(m==null)return false;
        Combat.marks.remove(m);x.push(x.t,x.start,-x.power);return true;
    }
    static boolean signature(Cast x){
        if(x.c.getHealth()<=x.power)return false;
        x.c.setHealth(x.c.getHealth()-x.power);return Combat.mark(x,x.c);
    }
    static boolean sulfur(Cast x){return fog(x);}
    static boolean fog(Cast x){
        return x.zone(5,e->{
            if(Combat.brand(x,e)==null)x.status(e,MobEffects.BLINDNESS,Settings.number("smokeRefresh"));
            else x.status(e,MobEffects.GLOWING,10);
            x.w.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,e.getX(),e.getY()+1,e.getZ(),4,.6,.4,.6,.01);
        });
    }
    static boolean infernal(Cast x){
        x.move(x.c,x.dir.scale(x.power).add(0,.5,0));var end=x.c.position();
        x.c.setDeltaMovement(x.c.getDeltaMovement().add(0,.25,0));x.c.hurtMarked=true;
        return x.run(4,i->{
            x.line(x.start,end);
            for(var e:x.near(x.start,x.power+x.r))if(Cast.distance(e.position(),x.start,end)<=x.r&&x.first(e))x.hit(e,Settings.value("trailDamage"));
            return true;
        });
    }
    static boolean fineprint(Cast x){
        return x.run(2,i->{
            if(i%10==0)x.ring(x.point,1);
            if(x.near(x.point,1).isEmpty())return true;
            x.ring(x.point,x.r);x.sound(x.point,SoundEvents.TNT_PRIMED);
            x.later(Settings.number("trapDelay"),()->{for(var e:x.near(x.point,x.r))x.hit(e,x.power);});return false;
        });
    }
    static boolean loan(Cast x){
        var s=Casting.state(x.c);if(s.debt>0)return false;
        s.spark=min(Settings.number(s.race+"_cap"),s.spark+(int)x.power);s.debt=Casting.now(x.c)+x.duration;return true;
    }
    static boolean ash(Cast x){return Combat.mark(x,x.c);}
    static boolean breach(Cast x){
        boolean any=false;
        for(var e:x.near(x.start,x.range)){
            var m=Combat.brand(x,e);if(m==null)continue;
            Combat.marks.remove(m);any=true;x.ring(e.position(),x.r);
            for(var target:x.near(e.position(),x.r))if(x.first(target))x.hit(target,x.power);
        }
        return any;
    }
    static boolean furnace(Cast x){
        return x.run(2,i->{
            double r=x.r*(1-(double)i/x.duration);x.ring(x.point,r);
            for(var e:x.near(x.point,r+.6))if(abs(e.position().distanceTo(x.point)-r)<.7&&x.first(e))x.hit(e,x.power);
            return true;
        });
    }
}
