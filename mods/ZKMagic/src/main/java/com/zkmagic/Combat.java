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

import net.minecraft.world.damagesource.*;
public final class Combat {
    static class Mark {
        Cast x; LivingEntity e; String id; long until; float left; Vec3 pos;
        Mark(Cast x,LivingEntity e,String id,int ticks){
            this.x=x;this.e=e;this.id=id;until=Casting.now(e)+ticks;left=x.power;pos=e.position();
        }
    }
    static final List<Mark> marks=new ArrayList<>();
    static Mark get(LivingEntity e,String id){
        for(var m:marks)if(m.e==e&&m.id.equals(id)&&m.until>Casting.now(e)&&m.x.valid(e)&&m.x.valid(m.x.c))return m;
        return null;
    }
    static boolean has(LivingEntity e,String id){return get(e,id)!=null;}
    static boolean mark(Cast x,LivingEntity e){return mark(x,e,x.id,x.duration);}
    static boolean mark(Cast x,LivingEntity e,String id,int ticks){
        marks.removeIf(m->m.e==e&&m.id.equals(id)&&(!id.equals("ember")||m.x.c==x.c));
        marks.add(new Mark(x,e,id,ticks));return true;
    }
    static Mark brand(Cast x,LivingEntity e){
        for(var m:marks)if(m.x.c==x.c&&m.e==e&&m.id.equals("ember"))return m;
        return null;
    }
    public static void jump(LivingEntity e){
        if(e.level().isClientSide)return;
        var m=get(e,"lynx");
        if(m==null)return;
        var v=e.getDeltaMovement();
        var motion=e.position().subtract(m.pos).multiply(1,0,1);
        var horizontal=v.multiply(1,0,1);
        if(motion.lengthSqr()>horizontal.lengthSqr())horizontal=motion;
        e.setDeltaMovement(horizontal.scale(m.left).add(0,v.y,0));
        e.hurtMarked=true;marks.remove(m);
    }
    static void reset(){marks.clear();swings.clear();}
    static void tick(){
        marks.removeIf(m->!m.x.valid(m.e)||!m.x.valid(m.x.c)||m.until<=Casting.now(m.e)||
            m.id.equals("vow")&&m.e.distanceTo(m.x.c)>m.x.range);
        for(var m:List.copyOf(marks)){
            var e=m.e;var x=m.x;
            if(m.id.equals("root")){e.setDeltaMovement(Vec3.ZERO);e.teleportTo(m.pos.x,m.pos.y,m.pos.z);}
            if(m.id.equals("walk")||m.id.equals("root"))e.setSprinting(false);
            if(m.id.equals("lynx")&&e.onGround())m.pos=e.position();
            if(Casting.now(e)%5==0)switch(m.id){
                case "judgment","ember"->x.ring(e.getEyePosition().add(0,.35,0),.35);
                case "dust","ancestor","conductor"->Fx.burst(x.w,x.school,e.position());
            }
        }
    }
    static final Map<LivingEntity,Long> swings=new WeakHashMap<>();
    static long attacks(LivingEntity e){return swings.getOrDefault(e,0L);}
    static void damage(LivingEntity e,DamageSource source,float taken,boolean blocked){
        if(!blocked&&taken>0){Casting.interrupt(e);combat(e);marks.removeIf(m->m.e==e&&(m.id.equals("liturgy")||m.id.equals("hands")));}
        if(!(source.getEntity() instanceof LivingEntity a)||a==e)return;
        combat(a);swings.merge(a,1L,Long::sum);
        if(blocked){
            var m=get(e,"iron");if(m!=null){marks.remove(m);m.x.push(a,e.position(),m.left);}return;
        }
        if(taken<=0)return;
        var state=Casting.states.get(a);if(state!=null)state.attack++;
        marks.removeIf(m->m.e==a&&(m.id.equals("bear")||m.id.equals("shroud")));
        var ash=get(e,"ash");
        if(ash!=null && !source.is(DamageTypes.INDIRECT_MAGIC)&&source.getDirectEntity()==a&&a.distanceTo(e)<=ash.x.range){
            marks.remove(ash);ash.x.hit(a,ash.left);
        }
        var j=get(a,"judgment");
        if(j!=null&&e.getHealth()+taken<e.getMaxHealth()/2){marks.remove(j);j.x.hit(a,j.left);}
        var prey=get(a,"hunt");
        if(prey!=null&&prey.x.t==e&&source.getDirectEntity()==a){
            var f=get(a,"falcon");
            if(f!=null&&a.fallDistance>0){marks.remove(f);a.fallDistance=0;f.x.hit(e,f.left);}
            var v=get(a,"viper");if(v!=null){marks.remove(v);mark(v.x,e,"venom",v.x.duration);}
            var z=get(a,"ancestor");if(z!=null&&!has(a,"tackle")){
                mark(z.x,a,"tackle",z.x.duration);root(z.x,e,Settings.number("tackleTicks"));
            }
        }
    }
    static void combat(LivingEntity e){
        if(school(e)!=null){var s=Casting.state(e);s.combat=Casting.now(e)+Settings.number("combatTicks");s.save(e);}
    }
    static void root(Cast x,LivingEntity e,int ticks){
        mark(x,e,"root",school(e)==DWARF&&x.school!=DWARF?ticks*Settings.number("dwarfPercent")/100:ticks);Casting.interrupt(e);
    }
    public static float heal(LivingEntity e,float amount){
        if(e.level().isClientSide)return amount;
        var m=get(e,"venom");return m==null?amount:amount*(1-m.left/100);
    }
    public static float health(LivingEntity e,DamageSource source,float next){
        if(e.level().isClientSide||marks.isEmpty())return next;
        float hp=e.getHealth(),loss=hp-next;if(loss<=0)return next;
        var b=get(e,"bear");var p=source.getSourcePosition();
        if(b!=null&&p!=null&&e.getLookAngle().dot(p.subtract(e.position()))>0)loss*=1-b.left/100;
        var g=get(e,"guide");if(g!=null&&source.is(net.minecraft.tags.DamageTypeTags.IS_FALL))loss*=1-g.left/100;
        if(has(e,"dome")&&source.getDirectEntity() instanceof AbstractArrow)loss*=.5f;
        var v=get(e,"vow");
        if(v!=null&&v.x.c!=e&&v.x.friend(e)&&!source.is(DamageTypes.MAGIC)){
            float part=min(v.left,loss*Settings.number("hitTransfer")/100);v.left-=part;loss-=part;
            if(v.left<=0)marks.remove(v);
            v.x.c.hurt(e.damageSources().magic(),part);
        }
        if(loss>=hp)for(var m:marks)if(m.id.equals("liturgy")&&m.x.c.distanceToSqr(m.x.start)<.01&&m.x.c!=e&&m.x.valid(m.x.c)&&
            m.x.c.distanceTo(e)<=m.x.r&&m.x.friend(e)&&m.x.valid(e)){
            marks.remove(m);return m.left;
        }
        return hp-loss;
    }
}
