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

final class Human {

    static boolean word(Cast x){
        shield(x,x.t);
        if(x.t.isBlocking())for(var e:x.near(x.point,x.r))
            if(e!=x.t&&x.friend(e)&&x.t.getLookAngle().dot(e.position().subtract(x.point).normalize())<-.7){shield(x,e);break;}
        return true;
    }
    static void shield(Cast x,LivingEntity e){
        if(e.getAbsorptionAmount()>=x.power)return;
        e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,x.duration,max(0,(int)ceil(x.power/4)-1)));
        e.setAbsorptionAmount(x.power);
    }
    static boolean hands(Cast x){
        long hit=Casting.state(x.c).hit;
        Combat.mark(x,x.c);
        return x.run(1,i->{
            if(!x.valid(x.t)||!x.friend(x.t)||x.c.distanceTo(x.t)>x.range||Casting.state(x.c).hit!=hit){Combat.marks.removeIf(m->m.x==x);return false;}
            if(i%6==0)x.line(x.c.getEyePosition(),x.mid(x.t));
            if(i==x.duration&&!x.engine("heal",x.power))x.t.heal(x.power);
            return true;
        });
    }
    static boolean vow(Cast x){return x.c!=x.t&&Combat.mark(x,x.t);}
    static boolean incense(Cast x){
        return x.zone(4,e->{if(x.friend(e)&&x.first(e)&&!e.removeEffect(MobEffects.POISON))e.removeEffect(MobEffects.WEAKNESS);});
    }
    static boolean judgment(Cast x){return Combat.mark(x,x.t);}
    static boolean bell(Cast x){
        var b=x.find(x.start,x.range,p->x.w.getBlockState(p).is(Blocks.BELL));
        if(b==null)return false;
        x.sound(b.getCenter(),SoundEvents.BELL_BLOCK);
        for(var e:x.near(b.getCenter(),x.r))if(x.foe(e)&&e.isInvisible())x.status(e,MobEffects.GLOWING,x.duration);
        return true;
    }
    static boolean threshold(Cast x){
        var a=x.point.add(x.side.scale(x.r));var b=x.point.subtract(x.side.scale(x.r));
        return x.run(1,i->{
            if(i%5==0)x.line(a,b);
            for(var e:x.near(x.point,x.r))if(x.foe(e)&&Cast.distance(e.position(),a,b)<.65){
                e.setDeltaMovement(Vec3.ZERO);e.hurtMarked=true;Combat.mark(x,e,"walk",(int)x.power);return false;
            }
            return true;
        });
    }
    static boolean pilgrimage(Cast x){
        List<Vec3> path=new ArrayList<>();Map<LivingEntity,Long> attacks=new HashMap<>();
        return x.run(5,i->{
            x.seen.clear();
            if(path.isEmpty()||path.getLast().distanceToSqr(x.c.position())>.2)path.add(x.c.position());
            for(var p:path)if(x.allowed(p)){
                Fx.dot(x.w,x.school,p);
                for(var e:x.near(p,x.r))if(x.friend(e)&&x.first(e)){
                    long count=Combat.attacks(e);
                    if(attacks.computeIfAbsent(e,k->count)==count)x.attribute(e,net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,x.power/100,7);
                }
            }
            return true;
        });
    }
    static boolean confession(Cast x){
        if(x.c==x.t)return false;
        for(var mark:Combat.marks)if(mark.e==x.t&&Set.of("venom","judgment","ember","knell","conductor").contains(mark.id)){
            if(!mark.x.valid(x.c))continue;
            mark.e=x.c;long prior=Casting.state(x.c).hit;
            x.later(x.duration,()->{if(Casting.state(x.c).hit==prior)Combat.marks.remove(mark);});
            return true;
        }
        for(var effect:List.copyOf(x.t.getActiveEffects()))if(effect.getEffect().value().getCategory()==MobEffectCategory.HARMFUL){
            var copy=new MobEffectInstance(effect);x.t.removeEffect(effect.getEffect());x.c.addEffect(copy);
            long hit=Casting.state(x.c).hit;
            x.later(x.duration,()->{if(Casting.state(x.c).hit==hit&&x.c.getEffect(copy.getEffect())==copy)x.c.removeEffect(copy.getEffect());});
            return true;
        }
        return false;
    }
    static boolean liturgy(Cast x){
        long hit=Casting.state(x.c).hit;Combat.mark(x,x.c);
        x.run(x.duration,1,i->{
            if(i%6==0)x.ring(x.start,x.r);
            return Combat.has(x.c,x.id)&&x.c.distanceToSqr(x.start)<.01&&Casting.state(x.c).hit==hit;
        },()->Combat.marks.removeIf(m->m.x==x));
        return true;
    }
}
