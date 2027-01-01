package com.nomosiki.entity;

import com.nomosiki.entity.ai.NomosikFormationCombat;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

/** Monk formation and diplomacy, ZKMagic's public caster tags. */
public final class MageEntity extends MonkEntity {
    public static final List<String> SCHOOLS = List.of("elf","human","demon","undead","atlantean","beastfolk","orc");

    private static final EntityDataAccessor<Boolean> ORC =
        SynchedEntityData.defineId(MageEntity.class, EntityDataSerializers.BOOLEAN);

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ORC, false);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getBoolean("OrcMage") || getTags().contains("zkmagic.ORC")) setSchool("orc");
        else entityData.set(ORC, false);
    }

    public boolean isOrcMage() { return entityData.get(ORC); }

    @Override public String getRaceTranslationKey() {
        return isOrcMage() ? "nomosiki.race.orc" : super.getRaceTranslationKey();
    }

    public MageEntity(EntityType<? extends MageEntity> type, Level level) {
        super(type, level);
        setSchool("elf");
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BLAZE_ROD));
        setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    // ZKMagic sends these entity events only to tracking clients of nomosiki:mage.
    private int chargeAt=-1000,releaseAt=-1000;
    @Override public void handleEntityEvent(byte event) {
        switch(event){
            case 101 -> {chargeAt=tickCount;releaseAt=-1000;}
            case 102 -> {chargeAt=-1000;releaseAt=tickCount;}
            case 103 -> {chargeAt=-1000;releaseAt=-1000;}
            default -> super.handleEntityEvent(event);
        }
    }
    public float chargeAge(float age){return age-chargeAt;}
    public float releaseAge(float age){return age-releaseAt;}

    public void setSchool(String school) {
        if (!SCHOOLS.contains(school)) throw new IllegalArgumentException(school);
        for (String id : SCHOOLS) removeTag("zkmagic." + id.toUpperCase(Locale.ROOT));
        entityData.set(ORC, school.equals("orc"));
        addTag("zk.mage");
        addTag("zkmagic." + school.toUpperCase(Locale.ROOT));
    }

    @Override protected boolean usesStarterGear() { return false; }

    @Override protected void registerGoals() {
        super.registerGoals();
        if (!FabricLoader.getInstance().isModLoaded("zkmagic")) return;
        // An unassigned mage can defend against monsters. Owned units use Nomosiki's target orders.
        targetSelector.addGoal(3,new NearestAttackableTargetGoal<Monster>(this,Monster.class,true) {
            @Override public boolean canUse() {
                return getOwnerUUID()==null && getCombatMode().runsAutoTargetSearch() && super.canUse();
            }
            @Override public boolean canContinueToUse() {
                return getOwnerUUID()==null && getCombatMode().runsAutoTargetSearch() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(0,new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK)); }
            @Override public boolean canUse() {
                var t=getTarget();
                if (t==null || !t.isAlive() || isAllyOrSelf(t) || getCombatMode()==NomosikCombatMode.PASSIVE
                    || getTags().contains("zk.off") || getTags().contains("zk.retreat")
                    || NomosikFormationCombat.shouldHoldFormationSlot(MageEntity.this)) return false;
                double d=distanceToSqr(t);
                int reach=getTags().contains("zkmagic.ORC")?6:16;
                return d>9 && d<=reach*reach && hasLineOfSight(t);
            }
            @Override public void tick() {
                getNavigation().stop();
                if (getTarget()!=null) getLookControl().setLookAt(getTarget(),40,40);
            }
        });
    }
}
