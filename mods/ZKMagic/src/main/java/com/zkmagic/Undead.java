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

final class Undead {

    static boolean chill(Cast x){Demon.bolt(x,x.t,false);return true;}
    static boolean shell(Cast x){
        if(Graves.take(x,1,false).isEmpty())return false;
        Human.shield(x,x.c);return true;
    }
    static boolean hand(Cast x){
        var g=Graves.closest(x);if(g==null)return false;
        for(var e:x.near(g,x.r))if(x.foe(e)){
            x.line(g,x.mid(e));Combat.root(x,e,x.duration);return true;
        }
        return false;
    }
    static boolean wisp(Cast x){
        var g=Graves.closest(x);if(g==null)return false;
        return x.run(2,i->{Fx.burst(x.w,x.school,x.start.lerp(g,(double)i/x.duration).add(0,1,0));return true;});
    }
    static boolean shroud(Cast x){
        for(var e:x.near(x.start,x.r))if(x.friend(e)){
            if(e.isSilent())continue;
            Combat.mark(x,e);e.setSilent(true);
            x.run(x.duration,1,i->Combat.has(e,x.id),()->e.setSilent(false));
        }
        return true;
    }
    static boolean exchange(Cast x){
        var g=Graves.closest(x);
        if(g==null||!x.clear(x.c.getEyePosition(),g.add(0,1,0))||!x.allowed(g)||
            !x.w.noCollision(x.c,x.c.getBoundingBox().move(g.subtract(x.start))))return false;
        Graves.take(x,1,false);x.c.teleportTo(g.x,g.y,g.z);return true;
    }
    static boolean knell(Cast x){return Combat.mark(x,x.t);}
    static boolean fence(Cast x){
        var g=Graves.take(x,1,false);if(g.isEmpty())return false;
        for(int k=0;k<(int)x.power;k++){
            var p=g.getFirst().add(x.side.scale(k-(x.power-1)/2));
            var prop=new Prop(x,p,Items.BONE_BLOCK,x.duration);
            x.run(1,i->{
                if(!prop.alive())return false;
                for(var e:x.near(p,1.8)){
                    double depth=e.position().subtract(p).dot(x.dir);
                    if(abs(e.position().subtract(p).dot(x.side))>.75||abs(depth)>.65)continue;
                    double from=new Vec3(e.xo,e.yo,e.zo).subtract(p).dot(x.dir);
                    x.move(e,x.dir.scale(copySign(.75,from)-depth));
                    e.setDeltaMovement(Vec3.ZERO);e.hurtMarked=true;
                }
                for(var a:x.w.getEntitiesOfClass(AbstractArrow.class,new AABB(p,p.add(0,2,0)).inflate(.6))){a.discard();prop.remove();}
                return true;
            });
        }
        return true;
    }
    static boolean order(Cast x){
        var g=Graves.take(x,1,true);if(g.isEmpty())return false;
        guard(x,g.getFirst(),x.duration);return true;
    }
    static void guard(Cast x,Vec3 g,int duration){
        var prop=new Prop(x,g,Items.SKELETON_SKULL,duration);prop.body.setInvisible(false);
        prop.body.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.STONE_SWORD));
        x.run(duration,20,i->{
            if(!prop.alive())return false;
            for(var e:x.near(g,x.r))if(x.foe(e)&&x.clear(g.add(0,1,0),x.mid(e))){
                prop.body.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,x.mid(e));
                prop.body.swing(net.minecraft.world.InteractionHand.MAIN_HAND,true);
                x.line(g,x.mid(e));x.hit(e,x.power);break;
            }
            return true;
        },prop::remove);
    }
    static boolean watch(Cast x){
        var g=Graves.take(x,(int)x.power,false);
        for(int k=0;k<g.size();k++){
            var p=x.start.add(x.dir.scale(2)).add(x.side.scale((k-(g.size()-1)/2.0)*2));
            var prop=new Prop(x,p,Items.SKELETON_SKULL,x.duration);
            prop.body.setInvisible(false);prop.body.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));
            x.line(g.get(k),p);
            x.run(1,i->{
                if(!prop.alive())return false;
                for(var a:x.w.getEntitiesOfClass(AbstractArrow.class,new AABB(p,p.add(0,2,0)).inflate(3))){
                    var barrier=new AABB(p,p.add(0,2,0)).inflate(1,.1,1);
                    if(barrier.contains(a.position())||barrier.clip(a.position(),a.position().add(a.getDeltaMovement())).isPresent()){
                        a.discard();Fx.burst(x.w,x.school,p);
                    }
                }
                return true;
            });
        }
        return !g.isEmpty();
    }
}
