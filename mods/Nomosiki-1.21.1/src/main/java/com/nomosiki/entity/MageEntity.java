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
    public static final List<String> SCHOOLS = List.of("elf","human","demon","undead","atlantean","beastfolk","orc","dwarf");

    private static final EntityDataAccessor<String> SCHOOL =
        SynchedEntityData.defineId(MageEntity.class, EntityDataSerializers.STRING);

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SCHOOL, "elf");
    }
    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        String egg = tag.getString("MageEgg");
        if (SCHOOLS.contains(egg) || tag.getBoolean("OrcMage")) {
            setSchool(tag.getBoolean("OrcMage") ? "orc" : egg);
            return;
        }
        for (String id : SCHOOLS) if (getTags().contains("zkmagic."+id.toUpperCase(Locale.ROOT))) {
            entityData.set(SCHOOL,id);
            break;
        }
    }
    public String school() { return entityData.get(SCHOOL); }
    public boolean isOrcMage() { return school().equals("orc"); }
    @Override public String getRaceTranslationKey() { return "nomosiki.mage."+school(); }
    @Override public NomosikRace defaultRace() { return isOrcMage() ? NomosikRace.ORC : NomosikRace.HUMAN; }

    private ItemStack tool(String suffix) {
        var key = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("zkmagic",school()+"_"+suffix);
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(key)
            .map(ItemStack::new).orElse(ItemStack.EMPTY);
    }
    private boolean equipped() {
        return !getMainHandItem().isEmpty() && getMainHandItem().is(tool("staff").getItem())
            && !getOffhandItem().isEmpty() && getOffhandItem().is(tool("book").getItem());
    }

    public MageEntity(EntityType<? extends MageEntity> type, Level level) {
        super(type, level);
        setSchool("elf");
        setDropChance(EquipmentSlot.OFFHAND, 0);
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
        entityData.set(SCHOOL, school);
        if (!level().isClientSide) {
            setItemSlot(EquipmentSlot.MAINHAND, tool("staff"));
            setItemSlot(EquipmentSlot.OFFHAND, tool("book"));
        }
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
                if (!equipped() || t==null || !t.isAlive() || isAllyOrSelf(t) || getCombatMode()==NomosikCombatMode.PASSIVE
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
