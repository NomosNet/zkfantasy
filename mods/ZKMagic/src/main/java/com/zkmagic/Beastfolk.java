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

final class Beastfolk {

    record Print(long time,Vec3 p){}
    static final Map<LivingEntity,Deque<Print>> trails=new HashMap<>();
    static LivingEntity prey(Cast x){
        var m=Combat.get(x.c,"hunt");
        return m!=null&&x.valid(m.x.t)?m.x.t:null;
    }
    static boolean hunt(Cast x){
        Combat.mark(x,x.c);
        var path=new ArrayDeque<Print>();trails.put(x.c,path);
        x.run(x.duration,4,i->{
            if(prey(x)!=x.t)return false;
            if(x.t.isInWater())path.clear();else path.addLast(new Print(Casting.now(x.c),x.t.position()));
            while(path.size()>30)path.removeFirst();
            if(i%12==0)for(var e:x.near(x.c.position(),x.r))if(x.friend(e)){
                var d=x.t.position().subtract(e.position()).normalize();
                x.line(x.mid(e),x.mid(e).add(d.scale(2)));
            }
            return true;
        },()->trails.remove(x.c,path));
        return true;
    }
    static boolean lynx(Cast x){return Combat.mark(x,x.c);}
    static boolean scent(Cast x){
        var path=trails.get(x.c);if(path==null||path.isEmpty())return false;
        for(var p:path)if(Casting.now(x.c)-p.time<=x.duration)Fx.dot(x.w,x.school,p.p);
        return true;
    }
    static boolean bear(Cast x){return Combat.mark(x,x.c);}
    static boolean falcon(Cast x){return prey(x)!=null&&Combat.mark(x,x.c);}
    static boolean fox(Cast x){
        return x.run(8,i->{x.line(x.start,x.start.add(x.dir.scale(x.power)));return true;});
    }
    static boolean viper(Cast x){return prey(x)!=null&&Combat.mark(x,x.c);}
    static boolean shoulder(Cast x){
        if(x.t==x.c||x.t.getHealth()>=x.t.getMaxHealth())return false;
        x.move(x.c,x.point.subtract(x.start));
        for(var e:x.near(x.c.position(),x.r))if(x.foe(e)){x.push(e,x.c.position(),x.power);break;}
        return true;
    }
    static void speed(Cast x,LivingEntity e,LivingEntity prey){
        var previous=x.movement.put(e.getUUID(),e.position());
        if(previous!=null&&e.position().subtract(previous).dot(prey.position().subtract(e.position()))>0)
            x.attribute(e,net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,x.power/100,6);
    }
    static boolean howl(Cast x){
        var t=prey(x);if(t==null)return false;
        var pack=x.near(x.start,x.r).stream().filter(x::friend).toList();
        for(var e:pack)x.movement.put(e.getUUID(),e.position());
        return x.run(5,i->{if(!x.valid(t))return false;
            for(var e:pack)if(x.valid(e))speed(x,e,t);return true;});
    }
    static boolean ancestor(Cast x){
        var prey=prey(x);if(prey==null)return false;
        Combat.mark(x,x.c);Combat.mark(x, x.c,"huntForm",x.duration);
        var m=Combat.get(x.c,"hunt");m.until=Casting.now(x.c)+x.duration;
        boolean[] ground={x.c.onGround()};double[] y={x.c.getY()};
        var form=Combat.get(x.c,"ancestor");
        return x.run(1,i->{
            if(!x.valid(prey))return false;
            if(i%10==1)Fx.form(x.c,-1);
            if(ground[0]&&!x.c.onGround()&&x.c.getY()>y[0]&&form.left>0){
                form.left--;x.move(x.c,prey.position().subtract(x.c.position()).normalize().scale(min(x.range,x.c.distanceTo(prey))));
            }
            ground[0]=x.c.onGround();y[0]=x.c.getY();return true;
        });
    }
}
