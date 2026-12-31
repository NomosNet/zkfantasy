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

final class Dwarf {

    static boolean rivet(Cast x){return Prop.shield(x,new Prop(x,x.start,Items.IRON_TRAPDOOR,x.duration));}
    static boolean hook(Cast x){
        var v=x.point.subtract(x.c.getEyePosition());
        x.line(x.c.getEyePosition(),x.point);x.move(x.c,v.normalize().scale(min(x.power,v.length())));return true;
    }
    static boolean smoke(Cast x){return Demon.fog(x);}
    static boolean rod(Cast x){return new Prop(x,x.point,Items.LIGHTNING_ROD,x.duration).alive();}
    static boolean intercept(Cast x){
        var rod=Prop.all.values().stream().filter(p->p.x.w==x.w&&p.x.id.equals("rod")&&p.alive()&&p.pos().distanceTo(x.point)<=p.x.r)
            .min(Comparator.comparingDouble(p->p.pos().distanceToSqr(x.point)));
        if(rod.isEmpty())return false;
        var p=rod.get();x.line(x.c.getEyePosition(),p.pos());p.remove();return true;
    }
    static boolean trap(Cast x){
        var p=new Prop(x,x.point,Items.HEAVY_WEIGHTED_PRESSURE_PLATE,x.duration);
        return x.run(1,i->{
            if(!p.alive())return false;
            for(var e:x.near(x.point,x.r)){Combat.root(x,e,(int)x.power);p.remove();return false;}
            return true;
        });
    }
    static boolean hammer(Cast x){
        BlockPos pos=null;double best=x.r*x.r+1;
        for(var p:BlockPos.withinManhattan(x.block,(int)x.r,(int)x.r,(int)x.r)){
            double d=p.distSqr(x.block);
            if(d>=best||d>x.r*x.r||!x.allowed(p.getCenter()))continue;
            if(x.w.isEmptyBlock(p)&&x.w.isEmptyBlock(p.above())&&!x.w.isEmptyBlock(p.below())&&
                !x.clear(x.c.getEyePosition(),p.getCenter())){pos=p.immutable();best=d;}
        }
        if(pos==null)return false;
        var prop=new Prop(x,pos.getCenter(),Items.RAW_IRON,x.duration);prop.body.setGlowingTag(true);return true;
    }
    static boolean scatter(Cast x){
        for(var e:x.near(x.start,x.range))if(e!=x.c&&x.c.hasLineOfSight(e)&&x.c.getLookAngle().dot(x.mid(e).subtract(x.c.getEyePosition()).normalize())>Settings.value("shotCosine"))
            x.hit(e,x.power*min(1,1-(e.distanceTo(x.c)-1)/x.range));
        x.move(x.c,x.dir.scale(-Settings.value("shotRecoil")));return true;
    }
    static boolean wire(Cast x){
        if(x.start.distanceTo(x.point)>x.range||x.start.distanceTo(x.point)<1||!x.clear(x.start.add(0,.15,0),x.point.add(0,.15,0)))return false;
        var a=new Prop(x,x.start,Items.TRIPWIRE_HOOK,x.duration);
        var b=new Prop(x,x.point,Items.TRIPWIRE_HOOK,x.duration);
        return x.run(1,i->{
            if(!a.alive()||!b.alive()){a.remove();b.remove();return false;}
            if(i%6==0)x.line(x.start,x.point);
            for(var e:x.near(x.point,x.range))if((e!=x.c||i>20)&&Cast.distance(e.position(),x.start,x.point)<x.r){
                x.sound(x.point,SoundEvents.BELL_BLOCK);
                x.w.addFreshEntity(new FireworkRocketEntity(x.w,x.point.x,x.point.y,x.point.z,new ItemStack(Items.FIREWORK_ROCKET)));
                a.remove();b.remove();return false;
            }
            return true;
        });
    }
    static boolean breech(Cast x){return Gear.forge(x);}
    static boolean bastion(Cast x){return Prop.shield(x,new Prop(x,x.point.subtract(x.dir),Items.PISTON,x.duration));}
}
