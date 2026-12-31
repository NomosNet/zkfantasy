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

final class Squad {
    static final Set<LivingEntity> mages=new HashSet<>();
    static void tick(){
        mages.removeIf(e->!e.isAlive()||e.isRemoved());
        for(var e:mages){
            if((Casting.now(e)+e.getId())%10!=0||school(e)==null||Ritual.busy(e)||!(e instanceof Mob mob))continue;
            var tags=e.getTags();if(tags.contains("zk.off")||tags.contains("zk.retreat"))continue;
            if(Casting.state(e).active!=null)continue;
            var w=(ServerLevel)e.level();
            var target=mob.getTarget();
            boolean defend=tags.contains("zk.save");
            boolean arrows=!w.getEntitiesOfClass(AbstractArrow.class,e.getBoundingBox().inflate(6)).isEmpty();
            var allies=w.getEntitiesOfClass(LivingEntity.class,e.getBoundingBox().inflate(6),a->Cast.ally(e,a)&&a.isAlive()&&e.hasLineOfSight(a));
            var hurt=allies.stream().filter(a->a.getHealth()<a.getMaxHealth()*.5&&!Casting.reserved(a))
                .min(Comparator.comparingDouble(LivingEntity::getHealth)).orElse(null);
            switch(school(e)){
                case HUMAN->{
                    if(hurt!=null&&castNpc(e,"hands",hurt))continue;
                    for(var a:allies)if(a.hasEffect(MobEffects.POISON)||a.hasEffect(MobEffects.WEAKNESS)){castNpc(e,"incense",a);break;}
                }
                case ELF->{if(arrows&&castNpc(e,"orbit",e))continue;if(!defend&&target!=null)castNpc(e,"polar",target);}
                case DEMON->{if(!defend&&target!=null)castNpc(e,Combat.has(target,"ember")?"collect":"ember",target);}
                case DWARF->{if(arrows)castNpc(e,"rivet",e);else if(tags.contains("zk.withdraw"))castNpc(e,"smoke",e);}
                case UNDEAD->{
                    if(e.getHealth()<e.getMaxHealth()&&!Graves.near(e,8).isEmpty()&&castNpc(e,"shell",e))continue;
                    if(!defend&&target!=null)castNpc(e,"chill",target);
                }
                case ATLANTEAN->{if(tags.contains("zk.withdraw"))castNpc(e,"mist",e);else if(!defend&&target!=null&&target.isInWater())castNpc(e,"harpoon",target);}
                case BEASTFOLK->{if(hurt!=null&&castNpc(e,"shoulder",hurt))continue;if(!defend&&target!=null)castNpc(e,"hunt",target);}
                case ORC->{if(arrows&&castNpc(e,"wind",e))continue;
                    var s=Casting.states.get(target);if(!defend&&s!=null&&(s.active!=null||s.opened>=0))castNpc(e,"crack",target);}
            }
        }
    }
}
