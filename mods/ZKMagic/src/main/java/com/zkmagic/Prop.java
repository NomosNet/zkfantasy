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

import net.minecraft.world.entity.decoration.ArmorStand;

final class Prop {
    static final Map<Entity,Prop> all=new HashMap<>();
    final ArmorStand body;
    final Cast x;
    Prop(Cast x,Vec3 p,Item item,int ticks){
        this.x=x;body=new ArmorStand(x.w,p.x,p.y-.65,p.z);
        var tag=new net.minecraft.nbt.CompoundTag();
        body.saveWithoutId(tag);tag.putBoolean("Small",true);tag.putInt("DisabledSlots",0x3f3f3f);
        body.load(tag);body.setInvisible(item!=Items.PLAYER_HEAD);body.setNoGravity(true);
        body.setItemSlot(EquipmentSlot.HEAD,new ItemStack(item));
        body.addTag("zkprop");body.setInvulnerable(true);
        all.put(body,this);x.w.addFreshEntity(body);
        x.run(ticks,1,i->{
            if(!alive()||x.id.equals("rivet")&&x.c.distanceToSqr(x.start)>.1)return false;
            if(i%10==1){
                if(x.id.equals("parallax")&&x.c instanceof ServerPlayer)Fx.form(body,x.c.getId());
                if(x.id.equals("order")||x.id.equals("watch"))Fx.form(body,-2);
            }
            if(i%10==0)Fx.burst(x.w,x.school,pos());
            return true;
        },this::remove);
    }
    Vec3 pos(){return body.position().add(0,.65,0);}
    boolean alive(){return body.isAlive()&&all.containsKey(body)&&x.allowed(pos());}
    void remove(){all.remove(body);Elf.nodes.remove(this);body.discard();}
    static boolean shield(Cast x,Prop drive){
        int[] left={(int)x.power};
        var center=drive==null?x.start:x.point;
        return x.run(1,i->{
            boolean orbit=x.id.equals("orbit");
            if(x.id.equals("rivet")&&x.c.distanceToSqr(center)>.1||drive!=null&&!drive.alive()||drive==null&&!orbit&&x.c.distanceToSqr(center)>.1)return false;
            var p=orbit?x.c.position():center;
            var dir=orbit?x.c.getLookAngle():x.dir;
            if(orbit){
                for(int k=0;k<left[0];k++)Fx.dot(x.w,x.school,p.add(cos(i*.25+k*PI),1,sin(i*.25+k*PI)));
            }else if(i%4==0)for(int h=0;h<3;h++){
                var a=p.add(0,h,0);x.line(a.add(x.side.scale(x.r)),a.subtract(x.side.scale(x.r)));
            }
            for(var arrow:x.w.getEntitiesOfClass(AbstractArrow.class,new AABB(p,p).inflate(x.r+1))){
                var v=arrow.getDeltaMovement();var d=arrow.position().subtract(p);
                if(v.dot(dir)>=0||d.dot(dir)<0||abs(d.dot(x.side))>x.r&&!orbit||abs(d.y-1)>1.5)continue;
                arrow.discard();Fx.burst(x.w,x.school,arrow.position());
                left[0]--;
                if(orbit)Visual.send(x.c,x.school,Visual.Stage.ORBIT_LEFT,x,left[0],null);
                if(left[0]<=0){if(drive!=null)drive.remove();return false;}
            }
            return true;
        });
    }
}
