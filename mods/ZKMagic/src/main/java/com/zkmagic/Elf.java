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

final class Elf {

    static final List<Prop> nodes=new ArrayList<>();
    static List<Prop> owned(Cast x){
        return nodes.stream().filter(p->p.x.c==x.c&&p.alive()&&p.pos().distanceTo(x.start)<=x.range)
            .sorted(Comparator.comparingDouble(p->p.pos().distanceToSqr(x.point))).toList();
    }
    static boolean node(Cast x,Vec3 p){
        var all=nodes.stream().filter(a->a.x.c==x.c).toList();
        if(all.size()>=Settings.number("nodeLimit"))all.getFirst().remove();
        var n=new Prop(x,p,Items.END_CRYSTAL,x.duration);
        nodes.add(n);return true;
    }
    static boolean polar(Cast x){
        x.line(x.c.getEyePosition(),x.t==x.c?x.point:x.mid(x.t));
        if(x.t!=x.c){x.hit(x.t,x.power);return true;}
        if(x.freeAim&&x.c.pick(x.range,1,false).getType()==HitResult.Type.MISS)return true;
        return !x.w.getBlockState(x.block).isAir()&&node(x,x.point);
    }
    static boolean dust(Cast x){return x.zone(5,e->{if(x.foe(e))Combat.mark(x,e,"dust",(int)x.power);});}
    static boolean orbit(Cast x){return Prop.shield(x,null);}
    static boolean comet(Cast x){x.move(x.c,x.dir.scale(x.power));return node(x,x.start);}
    static boolean twins(Cast x){
        var n=owned(x);if(n.size()<2)return false;
        var a=n.get(0);var b=n.get(1);
        return x.run(1,i->{
            if(!a.alive()||!b.alive())return false;
            if(i%4==0)x.line(a.pos(),b.pos());
            for(var e:x.near(a.pos().lerp(b.pos(),.5),a.pos().distanceTo(b.pos())/2+x.r))
                if(x.foe(e)&&Cast.distance(x.mid(e),a.pos(),b.pos())<x.r+e.getBbHeight()/2){
                    x.hit(e,x.power);return false;
                }
            return true;
        });
    }
    static boolean redshift(Cast x){
        var n=owned(x);if(n.isEmpty())return false;
        var a=n.getFirst();for(var e:x.near(a.pos(),x.r))if(x.foe(e))x.push(e,a.pos(),x.power);
        a.remove();return true;
    }
    static boolean parallax(Cast x){
        var n=owned(x);if(n.isEmpty())return false;
        var origin=n.getFirst().pos();
        var copy=new Prop(x,origin,Items.PLAYER_HEAD,x.duration);
        copy.body.setYRot(x.c.getYRot());
        return x.run(1,i->{
            var dest=origin.add(x.c.position().subtract(x.start));
            if(!copy.alive()||!x.allowed(dest))return false;
            copy.body.moveTo(dest.x,dest.y,dest.z,x.c.getYRot(),x.c.getXRot());
            for(var arrow:x.w.getEntitiesOfClass(AbstractArrow.class,copy.body.getBoundingBox().inflate(2))){
                if(arrow.getDeltaMovement().lengthSqr()>.01&&copy.body.getBoundingBox().inflate(.35).clip(arrow.position(),arrow.position().add(arrow.getDeltaMovement())).isPresent()){
                    arrow.discard();copy.remove();return false;
                }
            }
            return true;
        });
    }
    static boolean falling(Cast x){
        var n=owned(x);if(n.isEmpty())return false;
        var a=n.getFirst();if(!x.w.canSeeSky(BlockPos.containing(a.pos().add(0,.15,0))))return false;
        return x.run(1,i->{
            if(!a.alive()||!x.w.canSeeSky(BlockPos.containing(a.pos().add(0,.15,0))))return false;
            if(i%5==0)x.ring(a.pos(),x.r);
            if(i==x.duration)strike(x,a.pos(),x.r);
            return true;
        });
    }
    static void strike(Cast x,Vec3 p,double radius){
        x.line(p.add(0,14,0),p);
        for(var e:x.near(p,radius))if(x.foe(e))x.hit(e,x.power);
    }
    static boolean guide(Cast x){
        var n=owned(x);if(n.isEmpty())return false;
        var a=n.getFirst();
        return x.run(5,i->{
            if(!a.alive())return false;
            for(var e:x.near(a.pos(),x.r))if(Cast.ally(x.c,e)){
                Combat.mark(x,e,"guide",6);
                if(e instanceof ServerPlayer p)net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,new Wire("form:"+a.body.getId()+":-3"));
            }
            return true;
        });
    }
    static double cross(Vec3 a,Vec3 b,Vec3 p){return b.subtract(a).cross(p.subtract(a)).y;}
    static boolean inside(Vec3 a,Vec3 b,Vec3 c,Vec3 p){
        double u=cross(a,b,p),v=cross(b,c,p),w=cross(c,a,p);
        return abs(cross(a,b,c))>.01&&(min(u,min(v,w))>=0||max(u,max(v,w))<=0);
    }
    static boolean hunter(Cast x){
        var n=owned(x);if(n.size()!=3)return false;
        var a=n.get(0).pos();var b=n.get(1).pos();var c=n.get(2).pos();
        if(max(a.distanceTo(b),max(b.distanceTo(c),a.distanceTo(c)))>x.r||!inside(a,b,c,a))return false;
        Map<Integer,Vec3> impacts=new HashMap<>();
        return x.run(1,i->{
            if(n.stream().anyMatch(p->!p.alive()))return false;
            if(i%8==1){x.line(a,b);x.line(b,c);x.line(c,a);}
            if((i-1)%Settings.number("trianglePeriod")==0)for(var e:x.near(a,x.r))if(x.foe(e)&&inside(a,b,c,e.position())){
                x.ring(e.position(),Settings.value("triangleRadius"));impacts.put(i+Settings.number("triangleDelay"),e.position());break;
            }
            if(impacts.containsKey(i))strike(x,impacts.remove(i),Settings.value("triangleRadius"));
            return true;
        });
    }
}
