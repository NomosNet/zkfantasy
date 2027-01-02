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

final class Orc {

    static void lightning(Cast x,LivingEntity e,double amount){
        if(e==x.t)x.line(x.c.getEyePosition(),x.mid(e));
        x.hit(e,amount);
        var m=Combat.get(e,"conductor");
        if(m!=null){
            Combat.marks.remove(m);x.ring(e.position(),m.x.r);
            for(var a:x.near(e.position(),m.x.r))if(a!=e)x.hit(a,m.left);
        }
    }
    static boolean crack(Cast x){
        if(!Dwarf.intercept(x)){lightning(x,x.t,x.power);Casting.interrupt(x.t);}return true;
    }
    static boolean step(Cast x){
        var end=x.start.add(x.dir.scale(x.power));
        for(var e:x.near(x.start,x.power))if(e!=x.c&&Cast.distance(e.position(),x.start,end)<x.r&&x.c.hasLineOfSight(e)){
            x.move(x.c,x.dir.scale(max(0,x.c.distanceTo(e)-.8)));x.move(e,x.dir.scale(Settings.value("stepPush")));return true;
        }
        x.move(x.c,x.dir.scale(x.power));return true;
    }
    static boolean flash(Cast x){
        for(var e:x.near(x.start,x.r))if(x.foe(e)&&e.hasLineOfSight(x.c)&&e.getLookAngle().dot(x.start.subtract(e.position()))>0)
            x.status(e,MobEffects.BLINDNESS,x.duration);
        return true;
    }
    static boolean iron(Cast x){
        return (x.c.getMainHandItem().is(Items.SHIELD)||x.c.getOffhandItem().is(Items.SHIELD)
            ||x.c instanceof ServerPlayer p&&p.getInventory().items.stream().anyMatch(stack->stack.is(Items.SHIELD)))&&Combat.mark(x,x.c);
    }
    static boolean wind(Cast x){
        return x.run(1,i->{
            var p=x.c.position();if(i%5==0)x.line(p,p.add(x.side.scale(x.r)));
            for(var a:x.w.getEntitiesOfClass(AbstractArrow.class,new AABB(p,p).inflate(x.r)))
                if(a.position().subtract(p).dot(x.dir)>0&&x.seen.add(a.getUUID())){
                    a.setDeltaMovement(a.getDeltaMovement().add(x.side.scale(x.power)));a.hurtMarked=true;
                }
            return true;
        });
    }
    static boolean rumble(Cast x){
        x.run(x.range,1,i->{
            var p=x.start.add(x.dir.scale(i));
            if(!x.clear(x.start.add(0,1,0),p.add(0,1,0)))return false;
            var ground=x.w.clip(new net.minecraft.world.level.ClipContext(p.add(0,.6,0),p.add(0,-1.2,0),
                net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,x.c));
            if(ground.getType()==HitResult.Type.MISS)return false;
            p=ground.getLocation();
            x.ring(p,x.r);for(var e:x.near(p,x.r))if(x.foe(e))Combat.mark(x,e,"walk",x.duration);
            return true;
        },()->{});return true;
    }
    static boolean fork(Cast x){
        if(Dwarf.intercept(x))return true;
        lightning(x,x.t,x.power);int n=0;
        for(var e:x.near(x.point,x.r))if(e!=x.t&&x.t.hasLineOfSight(e)){
            x.line(x.mid(x.t),x.mid(e));x.hit(e,Settings.value("forkPower"));if(++n==Settings.number("forkCount"))break;
        }
        return true;
    }
    static boolean rhythm(Cast x){
        return x.run(20,i->{
            x.sound(x.c.position(),SoundEvents.NOTE_BLOCK_BASEDRUM.value());
            for(var e:x.near(x.c.position(),x.r))if(x.friend(e))x.attribute(e,net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE,x.power,20);
            return true;
        });
    }
    static boolean conductor(Cast x){return Combat.mark(x,x.t);}
    static boolean wedge(Cast x){
        return x.run(20,i->{
            var p=x.start.add(x.dir.scale((double)i*x.range/x.duration));
            if(!x.allowed(p)||!x.w.canSeeSky(BlockPos.containing(p)))return false;
            x.line(p.add(0,12,0),p);x.ring(p,x.r);x.sound(p,SoundEvents.LIGHTNING_BOLT_IMPACT);
            for(var e:x.near(p,x.r))if(e!=x.c&&x.w.canSeeSky(e.blockPosition())&&x.first(e)){
                x.hit(e,x.power);x.move(e,x.side.scale(e.position().subtract(p).dot(x.side)<0?-Settings.value("wedgePush"):Settings.value("wedgePush")));
            }
            return true;
        });
    }
}
