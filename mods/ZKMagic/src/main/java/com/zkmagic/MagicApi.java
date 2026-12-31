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

import java.util.function.*;
public final class MagicApi {
    public enum School {
        HUMAN(80,4,2,0xffcb53), ELF(120,5,2,0xc3a3ff), DEMON(100,6,3,0xfe3830),
        DWARF(0,0,0,0xcf7941), UNDEAD(110,3,2,0x68ffd1), ATLANTEAN(100,1,1,0x41caff),
        BEASTFOLK(70,4,3,0xacc649), ORC(60,3,2,0x709cff);
        public final int cap,regen,combat,color;
        School(int cap,int regen,int combat,int color){
            this.cap=cap; this.regen=regen; this.combat=combat; this.color=color;
        }
    }
    public record Balance(int cost,int castTicks,int cooldownTicks,float power,int durationTicks,int range,double radius) {
        public Balance(int cost,int cast,int cd,float power,int duration,int range){
            this(cost,cast,cd,power,duration,range,1);
        }
    }
    public record Spell(String id, School school, String recipe, String name, Balance defaults, Effect effect) {}
    public interface Effect { boolean apply(LivingEntity caster, LivingEntity target, Balance settings); }
    public interface Extension { void register(); }
    static final Map<String,Spell> spells = new LinkedHashMap<>();
    static final List<Function<LivingEntity,School>> providers = new ArrayList<>();
    static boolean frozen;

    public static void register(Spell s) {
        if (frozen || !(s.school==DWARF?s.recipe.equals(s.id):s.recipe.matches("[1-8]{1,8}")) ||
            !s.id.matches("[a-z0-9_]+") || s.effect==null ||
            spells.values().stream().anyMatch(x -> x.school==s.school && x.recipe.equals(s.recipe)) ||
            spells.putIfAbsent(s.id,s)!=null) throw new IllegalArgumentException(s.id);
    }
    public interface Rules {
        default boolean allies(LivingEntity a,LivingEntity b){return a.isAlliedTo(b);}
        default boolean allowed(LivingEntity caster,BlockPos pos,LivingEntity target){
            return !caster.getTags().contains("zkmagic.peace") && (target==null || !target.getTags().contains("zkmagic.peace"));
        }
        default boolean unit(LivingEntity e){return e instanceof ServerPlayer || school(e)!=null ||
            net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getNamespace().equals("nomosiki");}
        default String kingdom(LivingEntity e){return e.getTeam()==null?e.getStringUUID():e.getTeam().getName();}
        default boolean canSummon(LivingEntity e,int count){return true;}
    }
    static Rules rules=new Rules(){};
    public static void registerRules(Rules value){rules=Objects.requireNonNull(value);}
    public static void registerCaster(Function<LivingEntity,School> provider){providers.add(provider);}
    public static School school(LivingEntity e){
        for(var p:providers){var result=p.apply(e); if(result!=null)return result;}
        for(var s:School.values()) if(e.getTags().contains("zkmagic."+s))return s;
        return null;
    }
    public static ItemStack runePlate(School race,int number){
        if(race==null||race==DWARF||number<3||number>7)throw new IllegalArgumentException("rune");
        var item=new ItemStack(Gear.items.get("plate"));
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,item,n->{
            n.putString("zkSchool",race.name());n.putInt("zkRune",number);
        });
        item.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,Component.translatable("zk."+race+"."+number));
        return item;
    }
    public static boolean learnRune(ServerPlayer p,School race,int number){
        if(race==null||race==DWARF||race!=school(p)||number<3||number>8)return false;
        var state=Casting.state(p);int bit=1<<(number-1);
        if((state.mask&bit)!=0)return false;
        state.mask|=bit;state.save(p);return true;
    }
    public static boolean assignRitualMage(LivingEntity npc){
        return npc.level() instanceof ServerLevel && !(npc instanceof ServerPlayer) && npc.getTags().contains("zk.mage") && Ritual.enroll(npc);
    }
    public static boolean castNpc(LivingEntity mage,String id,LivingEntity target){
        var s=spells.get(id);
        return mage.level() instanceof ServerLevel && !(mage instanceof net.minecraft.world.entity.player.Player)
            && target!=null && s!=null && !Effects.high.contains(id) && Casting.start(mage,s,target,0,false);
    }
}
