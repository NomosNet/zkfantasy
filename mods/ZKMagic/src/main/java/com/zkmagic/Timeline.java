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

import java.util.function.IntPredicate;
final class Timeline {
    static final List<Timeline> jobs=new ArrayList<>();
    final Cast x;
    final int ticks,step;
    final IntPredicate action;
    final Runnable end;
    int age;
    Timeline(Cast x,int ticks,int step,IntPredicate action,Runnable end){
        this.x=x;this.ticks=ticks;this.step=step;this.action=action;this.end=end;
    }
    static void add(Cast x,int ticks,int step,IntPredicate action,Runnable end){
        jobs.add(new Timeline(x,ticks,step,action,end));
    }
    static void tick(){
        for(int k=jobs.size()-1;k>=0;k--){
            var j=jobs.get(k);var x=j.x;
            j.age++;
            if(!x.valid(x.c)||!x.allowed(x.point)||(j.age%j.step==0&&!j.action.test(j.age))||j.age>=j.ticks){
                jobs.remove(k);j.end.run();
                if(j.ticks>=40 && x.valid(x.c))x.sound(x.point,SoundEvents.AMETHYST_BLOCK_CHIME);
            }
        }
    }
    static void reset(){for(var j:List.copyOf(jobs))j.end.run();jobs.clear();}
}
