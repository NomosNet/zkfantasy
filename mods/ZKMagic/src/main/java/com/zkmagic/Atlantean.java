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

final class Atlantean {

    static boolean harpoon(Cast x){
        x.line(x.c.getEyePosition(),x.mid(x.t));x.hit(x.t,x.power);
        x.push(x.t,x.start,x.t.isInWater()?-Settings.value("harpoonWet"):-Settings.value("harpoonDry"));return true;
    }
    static boolean mist(Cast x){return Demon.fog(x);}
    static boolean pearl(Cast x){x.status(x.t,MobEffects.WATER_BREATHING,x.duration);return true;}
    static boolean crest(Cast x){
        if(!x.c.isInWater()||x.w.isWaterAt(x.c.blockPosition().above()))return false;
        int n=0;
        for(int i=1;i<=x.power;i++){
            var p=BlockPos.containing(x.start.add(x.dir.scale(i)));
            if(!x.w.hasChunkAt(p)||!x.w.isWaterAt(p)&&!x.w.isWaterAt(p.below())||x.w.isWaterAt(p.above()))break;
            n=i;
        }
        x.move(x.c,x.dir.scale(n));x.line(x.start,x.c.position());return n>0;
    }
    static boolean salt(Cast x){
        x.attribute(x.t,net.minecraft.world.entity.ai.attributes.Attributes.ARMOR,x.power,x.duration);
        x.attribute(x.t,net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,-Settings.value("saltSlow")/100,x.duration);return true;
    }
    static boolean depth(Cast x){
        x.ring(x.start,x.r);
        for(var e:x.near(x.start,x.r))if(e.isInWater()&&x.foe(e))x.status(e,MobEffects.GLOWING,x.duration);
        return true;
    }
    static boolean bubble(Cast x){
        if(!x.t.isInWater()||x.t instanceof ServerPlayer&&!x.t.isShiftKeyDown())return false;
        return x.run(1,i->{
            if(!x.valid(x.t)||!x.t.isInWater())return false;
            double y=x.t.getY();x.move(x.t,new Vec3(0,x.power/x.duration,0));x.t.setAirSupply(x.t.getMaxAirSupply());
            if(i%4==0)x.ring(x.mid(x.t),.6);
            return x.t.getY()>y;
        });
    }
    static void wet(Cast x,LivingEntity e){e.clearFire();Combat.mark(x,e,"wet",Settings.number("wetTicks"));}
    static boolean ebb(Cast x){
        var water=x.water(true);if(water==null)return false;
        x.line(x.start,x.point);
        for(var e:x.near(x.start,x.range))if(Cast.distance(e.position(),x.start,x.point)<=x.r){
            wet(x,e);x.push(e,water.getCenter(),-x.power);
        }
        return true;
    }
    static boolean whirlpool(Cast x){
        if(x.water()==null)return false;
        return x.zone(4,e->{if(e.isInWater()){
            var d=x.point.subtract(e.position()).normalize();
            x.move(e,new Vec3(d.x-d.z,0,d.z+d.x).scale(Settings.value("spinPercent")/100));wet(x,e);
        }});
    }
    static boolean wave(Cast x){
        var water=x.water(true);if(water==null)return false;
        var edge=water;
        for(int i=1;i<=x.range;i++){
            var ahead=BlockPos.containing(water.getCenter().add(x.dir.scale(i)));
            if(!x.allowed(ahead.getCenter())||!x.w.isWaterAt(ahead))break;
            edge=ahead;
        }
        var origin=edge.getCenter();
        return x.run(1,i->{
            var p=origin.add(x.dir.scale((double)i*x.range/x.duration));
            if(!x.clear(origin.add(0,1,0),p.add(0,1,0)))return false;
            var a=p.add(x.side.scale(x.r));var b=p.subtract(x.side.scale(x.r));
            x.line(a,b);
            for(var e:x.near(p,x.r))if(Cast.distance(e.position(),a,b)<1.6&&x.clear(p.add(0,1,0),x.mid(e))&&x.first(e)){
                wet(x,e);x.move(e,x.dir.scale(x.power));
            }
            return true;
        });
    }
}
