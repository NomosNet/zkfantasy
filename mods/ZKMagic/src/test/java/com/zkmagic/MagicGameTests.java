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

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.*;
public class MagicGameTests implements FabricGameTest {
    @GameTest(template=EMPTY_STRUCTURE)
    public void mageKits(GameTestHelper h){
        for(var race:School.values()){
            String name=race.name().toLowerCase(Locale.ROOT);
            var p=player(h,race,"Kit"+name);
            h.assertTrue(Casting.focus(p),"matching "+race);
            var state=Casting.state(p);
            state.mask=173;
            state.opened=Casting.now(p);
            Gear.updateBook(p,state);
            var tag=p.getOffhandItem().get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag();
            h.assertTrue(tag.getBoolean("zkOpen")&&tag.getInt("zkMask")==173,"book data");
            state.opened=-1;
            Gear.updateBook(p,state);
            h.assertTrue(!p.getOffhandItem().get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag().getBoolean("zkOpen"),"closed");
            p.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Gear.items.get(race==ELF?"human_book":"elf_book")));
            h.assertTrue(!Casting.focus(p),"wrong school");
            if(!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("nomosiki"))continue;
            var id=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("nomosiki",name+"_mage_spawn_egg");
            var egg=(SpawnEggItem)net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id);
            var stack=new ItemStack(egg);
            var mage=(LivingEntity)egg.getType(stack).spawn(h.getLevel(),stack,null,h.absolutePos(new BlockPos(2,2,2)),MobSpawnType.SPAWN_EGG,false,false);
            h.assertTrue(mage!=null&&school(mage)==race&&Casting.focus(mage),"egg "+race);
            mage.discard();
        }
        h.succeed();
    }
    @GameTest(template=EMPTY_STRUCTURE)
    public void releaseDirection(GameTestHelper h){
        var caster=player(h,ORC,"FreeAim");
        caster.setYRot(90);caster.setXRot(0);
        var target=h.spawn(EntityType.COW,2,2,6);target.setNoAi(true);target.setNoGravity(true);
        h.assertTrue(Casting.start(caster,spells.get("crack"),null,0,false),"player cast without a target");
        h.runAfterDelay(4,()->{
            var delta=target.getBoundingBox().getCenter().subtract(caster.getEyePosition());
            caster.setYRot((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));
            caster.setXRot((float)-Math.toDegrees(Math.atan2(delta.y,delta.horizontalDistance())));
        });
        h.runAfterDelay(13,()->{h.assertTrue(target.getHealth()<target.getMaxHealth(),"final aim");h.succeed();});
    }
    @GameTest(template=EMPTY_STRUCTURE)
    public void squadCommand(GameTestHelper h){
        if(!net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("nomosiki")){
            h.assertTrue(!(rules instanceof Nomos),"optional integration");h.succeed();return;
        }
        var owner=player(h,HUMAN,"Commander");
        try{
            int n=h.getLevel().getServer().getCommands().getDispatcher().execute("nomosik squad mages demon 2",
                owner.createCommandSourceStack().withPermission(2));
            h.assertTrue(n==2,"spawned two mages");
        }catch(com.mojang.brigadier.exceptions.CommandSyntaxException ex){throw new AssertionError(ex);}
        var members=Squad.mages.stream().filter(e->school(e)==DEMON&&Cast.ally(e,owner)).toList();
        h.assertTrue(members.size()==2,"owner and school");
        members.forEach(Entity::discard);
        h.succeed();
    }
    private static LivingEntity shooter(GameTestHelper h,School school){
        var mage=h.spawn(EntityType.PIG,1,2,1);
        mage.setNoAi(true);mage.setNoGravity(true);
        mage.addTag("zkmagic."+school);mage.setYRot(0);mage.setXRot(0);
        return mage;
    }
    @GameTest(template=EMPTY_STRUCTURE)
    public void freeShot(GameTestHelper h){
        var mage=shooter(h,DEMON);
        h.assertTrue(Casting.start(mage,spells.get("ember"),null,0,true),"cast into empty air");
        var victim=h.spawn(EntityType.COW,4,2,6);victim.setNoAi(true);victim.setNoGravity(true);
        h.runAfterDelay(10,()->victim.setPos(mage.position().add(0,0,5)));
        h.runAfterDelay(18,()->{
            h.assertTrue(Combat.has(victim,"ember"),"moving enemy entered the shot");
            h.succeed();
        });
    }
    @GameTest(template=EMPTY_STRUCTURE)
    public void shotStopsAtWall(GameTestHelper h){
        var mage=shooter(h,UNDEAD);
        var victim=h.spawn(EntityType.COW,1,2,5);victim.setNoAi(true);victim.setNoGravity(true);
        h.setBlock(1,2,3,Blocks.STONE);
        h.assertTrue(Casting.start(mage,spells.get("chill"),null,0,true),"wall does not prevent launch");
        h.runAfterDelay(18,()->{
            h.assertTrue(victim.getHealth()==victim.getMaxHealth()&&!victim.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),"wall");
            h.assertTrue(Casting.state(mage).cooldown.containsKey("chill"),"miss pays cooldown");h.succeed();
        });
    }
    @GameTest(template=EMPTY_STRUCTURE)
    public void boltDoesNotTurn(GameTestHelper h){
        var mage=shooter(h,ATLANTEAN);
        var victim=h.spawn(EntityType.COW,1,2,6);victim.setNoAi(true);victim.setNoGravity(true);
        h.assertTrue(Casting.start(mage,spells.get("harpoon"),null,0,true),"free harpoon");
        h.runAfterDelay(10,()->victim.setPos(mage.position().add(3,0,5)));
        h.runAfterDelay(18,()->{h.assertTrue(victim.getHealth()==victim.getMaxHealth(),"dodged");h.succeed();});
    }
    @GameTest(template=EMPTY_STRUCTURE)
    public void lightningMiss(GameTestHelper h){
        var mage=shooter(h,ORC);
        h.assertTrue(Casting.start(mage,spells.get("crack"),null,0,true),"free ray");
        h.runAfterDelay(13,()->{
            h.assertTrue(mage.getHealth()==mage.getMaxHealth()&&Casting.state(mage).cooldown.containsKey("crack"),"no self hit");
            h.succeed();
        });
    }
    @GameTest(template=EMPTY_STRUCTURE,timeoutTicks=90)
    public void mageCombat(GameTestHelper h){
        var type=net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getOptional(
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("nomosiki","mage"));
        boolean installed=net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("nomosiki");
        h.assertTrue(!installed||type.isPresent(),"missing Nomosiki mage");
        var mage=(Mob)h.spawn(type.orElse(EntityType.COW),1,2,1);
        if(!installed){mage.addTag("zk.mage");mage.addTag("zkmagic.ELF");Squad.mages.add(mage);}
        h.assertTrue(Squad.mages.contains(mage)&&school(mage)==ELF,"mage registered");
        var victim=h.spawn(EntityType.ZOMBIE,1,2,6);victim.setNoAi(true);victim.setNoGravity(true);
        if(installed){
            h.assertTrue(Casting.focus(mage),"spawned mage equipment");
            var book=mage.getOffhandItem();var staff=mage.getMainHandItem();
            mage.setItemSlot(EquipmentSlot.OFFHAND,ItemStack.EMPTY);
            h.assertTrue(!castNpc(mage,"polar",victim),"missing book");
            mage.setItemSlot(EquipmentSlot.OFFHAND,book);
            mage.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
            h.assertTrue(!castNpc(mage,"polar",victim),"missing staff");
            mage.setItemSlot(EquipmentSlot.MAINHAND,staff);
        }
        victim.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));
        mage.setNoGravity(true);mage.setTarget(victim);
        h.succeedWhen(()->h.assertTrue(Casting.state(mage).cooldown.containsKey("polar")
            &&victim.getHealth()<victim.getMaxHealth(),"mage cast at a hostile target"));
    }
    @GameTest(template=EMPTY_STRUCTURE,timeoutTicks=120)
    public void castAndCooldown(GameTestHelper h){
        var mage=h.spawn(EntityType.COW,1,2,1);var enemy=h.spawn(EntityType.PIG,3,2,1);
        mage.setNoAi(true);enemy.setNoAi(true);mage.addTag("zkmagic.ORC");
        h.assertTrue(!castNpc(mage,"wedge",enemy),"ultimate");
        h.assertTrue(!castNpc(mage,"polar",enemy),"race");
        h.assertTrue(castNpc(mage,"crack",enemy),"start");
        h.assertTrue(!castNpc(mage,"crack",enemy),"concurrent");
        h.assertTrue(Casting.state(mage).spark==55,"reserve");
        h.runAfterDelay(12,()->{
            h.assertTrue(enemy.getHealth()<enemy.getMaxHealth(),"damage");
            h.assertTrue(!castNpc(mage,"crack",enemy),"cooldown");h.succeed();
        });
    }
    @GameTest(template=EMPTY_STRUCTURE)
    public void interrupt(GameTestHelper h){
        var mage=h.spawn(EntityType.COW,1,2,1);mage.addTag("zkmagic.HUMAN");
        h.assertTrue(castNpc(mage,"word",mage),"start");
        mage.hurt(mage.damageSources().magic(),1);
        h.assertTrue(Casting.state(mage).active==null&&Casting.state(mage).spark==75,"lost reserve");
        h.runAfterDelay(12,()->{h.assertTrue(mage.getAbsorptionAmount()==0,"interrupt");h.succeed();});
    }
    @GameTest(template=EMPTY_STRUCTURE)
    public void graves(GameTestHelper h){
        var mage=h.spawn(EntityType.COW,1,2,1);mage.addTag("zkmagic.UNDEAD");
        var dead=h.spawn(EntityType.PIG,2,2,1);dead.addTag("zkmagic.ELF");dead.kill();
        var a=spells.get("shell");
        h.assertTrue(a.effect().apply(mage,mage,a.defaults()),"first use");
        h.assertTrue(!a.effect().apply(mage,mage,a.defaults()),"double use");
        h.assertTrue(mage.getAbsorptionAmount()==4,"shield");h.succeed();
    }

    @GameTest(template=EMPTY_STRUCTURE,timeoutTicks=120)
    public void prayer(GameTestHelper h){
        var mage=h.spawn(EntityType.COW,1,2,1);mage.setNoAi(true);mage.addTag("zkmagic.HUMAN");
        mage.setHealth(3);
        h.assertTrue(castNpc(mage,"hands",mage),"prayer");
        h.runAfterDelay(35,()->h.assertTrue(mage.getHealth()==3,"early heal"));
        h.runAfterDelay(82,()->{h.assertTrue(mage.getHealth()==7,"healing "+mage.getHealth());h.succeed();});
    }
    @GameTest(template=EMPTY_STRUCTURE)
    public void pact(GameTestHelper h){
        var mage=h.spawn(EntityType.COW,1,2,1);mage.addTag("zkmagic.DEMON");mage.setNoAi(true);
        var t=h.spawn(EntityType.PIG,3,2,1);t.setNoAi(true);
        h.assertTrue(castNpc(mage,"ember",t),"orb");
        h.runAfterDelay(18,()->{
            h.assertTrue(Combat.has(t,"ember"),"brand");h.assertTrue(castNpc(mage,"collect",t),"collect");
        });
        h.runAfterDelay(42,()->{h.assertTrue(!Combat.has(t,"ember"),"spent");h.succeed();});
    }
    @GameTest(template=EMPTY_STRUCTURE)
    public void starAndResistance(GameTestHelper h){
        var mage=h.spawn(EntityType.COW,1,2,1);mage.addTag("zkmagic.ELF");mage.setNoAi(true);
        var t=h.spawn(EntityType.PIG,3,2,1);t.addTag("zkmagic.DWARF");t.setNoAi(true);
        h.assertTrue(castNpc(mage,"polar",t),"polar");
        h.runAfterDelay(15,()->{h.assertTrue(t.getHealth()==8.5f,"damage "+t.getHealth());h.succeed();});
    }
    @GameTest(template=EMPTY_STRUCTURE)
    public void engineer(GameTestHelper h){
        var e=h.spawn(EntityType.COW,1,2,1);e.setNoAi(true);e.addTag("zkmagic.DWARF");
        h.assertTrue(!castNpc(e,"rivet",e),"no charge");
        e.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Gear.items.get("charge"),2));
        h.assertTrue(castNpc(e,"rivet",e),"device");
        h.runAfterDelay(24,()->{
            h.assertTrue(e.getOffhandItem().getCount()==1,"charge");
            h.assertTrue(Prop.all.values().stream().anyMatch(a->a.x.c==e&&a.alive()),"deployment");h.succeed();
        });
    }
    @GameTest(template=EMPTY_STRUCTURE)
    public void tide(GameTestHelper h){
        var e=h.spawn(EntityType.COW,1,2,1);e.addTag("zkmagic.ATLANTEAN");e.setNoAi(true);
        h.assertTrue(castNpc(e,"pearl",e),"pearl");
        h.runAfterDelay(24,()->{h.assertTrue(e.hasEffect(MobEffects.WATER_BREATHING),"breathing");h.succeed();});
    }
    @GameTest(template=EMPTY_STRUCTURE)
    public void pack(GameTestHelper h){
        var e=h.spawn(EntityType.COW,1,2,1);e.addTag("zkmagic.BEASTFOLK");e.setNoAi(true);
        var a=h.spawn(EntityType.PIG,3,2,1);a.setNoAi(true);
        h.assertTrue(castNpc(e,"hunt",a),"hunt");
        h.runAfterDelay(16,()->{h.assertTrue(Combat.get(e,"hunt").x.t==a,"prey");h.succeed();});
    }

    private ServerPlayer player(GameTestHelper h,School race,String name){
        var profile=new com.mojang.authlib.GameProfile(UUID.randomUUID(),name);
        var p=net.fabricmc.fabric.api.entity.FakePlayer.get(h.getLevel(),profile);
        p.setPos(h.absolutePos(new BlockPos(2,2,2)).getBottomCenter());
        p.addTag("zkmagic."+race);
        p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Gear.items.get(race.name().toLowerCase(java.util.Locale.ROOT)+"_staff")));
        p.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Gear.items.get(race.name().toLowerCase(java.util.Locale.ROOT)+"_book")));
        return p;
    }
    @GameTest(template=EMPTY_STRUCTURE,timeoutTicks=270)
    public void ritual(GameTestHelper h){
        h.setBlock(2,1,2,Blocks.LODESTONE);
        var a=player(h,HUMAN,"Lead");var b=player(h,HUMAN,"Second");var c=player(h,HUMAN,"Third");
        h.assertTrue(Ritual.begin(a,false)&&Ritual.enroll(b)&&Ritual.enroll(c),"start ritual");
        h.assertTrue(Casting.state(a).spark==65,"reserve");
        Ritual.input(a,"+121");Ritual.input(b,"+11");Ritual.input(c,"+22");
        h.runAfterDelay(205,()->{
            h.assertTrue(!Ritual.busy(a)&&Casting.state(a).knows("8")&&Casting.state(b).knows("8")&&Casting.state(c).knows("8"),"legendary");
            h.succeed();
        });
    }
    @GameTest(template=EMPTY_STRUCTURE)
    public void forge(GameTestHelper h){
        h.setBlock(2,1,2,Blocks.BLAST_FURNACE);
        var smith=player(h,DWARF,"Smith");var elf=player(h,ELF,"Elf");
        elf.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Gear.items.get("plate")));
        h.assertTrue(!Gear.inscribe(elf,"word")&&Gear.inscribe(elf,"polar"),"plate");
        smith.getInventory().add(elf.getMainHandItem().copy());
        smith.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Gear.items.get("breech")));
        smith.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.IRON_SWORD));
        smith.getInventory().add(new ItemStack(Gear.items.get("charge")));
        h.assertTrue(Casting.start(smith,spells.get("breech"),null,0,false),"forge start");
        h.runAfterDelay(22,()->{
            h.assertTrue(Gear.charges(smith.getOffhandItem())==3,"charges");
            h.assertTrue(!Casting.start(smith,spells.get("polar"),null,-1,false),"foreign magic");
            elf.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Gear.items.get("breech")));
            elf.setItemSlot(EquipmentSlot.OFFHAND,smith.getOffhandItem().copy());
            h.assertTrue(Gear.sealed(elf,"polar"),"seal");
            Gear.spend(elf,true);h.assertTrue(Gear.charges(elf.getOffhandItem())==2,"consume");
            h.succeed();
        });
    }
    @GameTest(template=EMPTY_STRUCTURE)
    public void playerDefense(GameTestHelper h){
        class Defender extends net.fabricmc.fabric.api.entity.FakePlayer {
            Defender(){super(h.getLevel(),new com.mojang.authlib.GameProfile(UUID.randomUUID(),"Bear"));}
            void strike(LivingEntity e){actuallyHurt(e.damageSources().mobAttack(e),4);}
            @Override public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source){return false;}
        }
        var p=new Defender();
        p.setPos(h.absolutePos(new BlockPos(2,2,2)).getBottomCenter());
        p.addTag("zkmagic.BEASTFOLK");
        var enemy=h.spawn(EntityType.COW,2,2,3);
        p.setYRot(0);p.setXRot(0);
        h.assertTrue(spells.get("bear").effect().apply(p,p,spells.get("bear").defaults()),"bear");
        p.strike(enemy);
        h.assertTrue(p.getHealth()==18,"blocked half "+p.getHealth());
        p.setYRot(180);p.strike(enemy);
        h.assertTrue(p.getHealth()==14,"rear hit "+p.getHealth());h.succeed();
    }

    // Exercise every built-in effect with its prerequisites. Resource checks and
    // targeting are exercised separately via castNpc, the forge and ritual tests.
    private void schoolEffects(GameTestHelper h,School race){
        var level=h.getLevel();
        var caster=h.spawn(EntityType.COW,2,2,2);
        caster.setNoAi(true);caster.setNoGravity(true);caster.addTag("zkmagic."+race);
        var enemy=h.spawn(EntityType.PIG,2,2,4);enemy.setNoAi(true);enemy.setNoGravity(true);
        var friend=h.spawn(EntityType.COW,3,2,2);friend.setNoAi(true);friend.setNoGravity(true);
        var board=level.getScoreboard();var team=board.addPlayerTeam("zk"+caster.getId());
        board.addPlayerToTeam(caster.getScoreboardName(),team);
        board.addPlayerToTeam(friend.getScoreboardName(),team);
        var origin=caster.position();var goal=enemy.position();
        h.setBlock(1,2,1,Blocks.BELL);
        h.setBlock(2,3,5,Blocks.STONE);
        h.setBlock(2,2,5,Blocks.STONE);
        h.setBlock(2,1,6,Blocks.STONE);
        h.setBlock(2,1,2,Blocks.STONE);
        caster.setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));
        if(race==ATLANTEAN){
            for(int i=2;i<=4;i++)h.setBlock(2,2,i,Blocks.WATER);h.setBlock(3,2,2,Blocks.WATER);
            caster.baseTick();friend.baseTick();
        }
        if(race==ELF){
            var n=new Cast(caster,caster,"polar",spells.get("polar").defaults());
            Elf.node(n,origin);Elf.node(n,origin.add(2,0,0));Elf.node(n,origin.add(0,0,2));
        }
        for(var a:spells.values())if(a.school()==race){
            String id=a.id();
            if(id.equals("breech"))continue; // forge() uses an actual player inventory
            caster.setPos(origin);caster.setYRot(0);caster.setXRot(0);
            enemy.setPos(goal);friend.setHealth(3);
            var target=switch(Effects.aims.get(id)){
                case FOE,RAY,ANY->(LivingEntity)enemy;
                case ALLY->friend;
                default->caster;
            };
            if(id.equals("confession"))friend.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,120));
            if(id.equals("collect")||id.equals("breach"))
                Combat.mark(new Cast(caster,enemy,"ember",spells.get("ember").defaults()),enemy);
            if(id.equals("scent"))Beastfolk.trails.get(caster).add(new Beastfolk.Print(level.getGameTime(),goal));
            if(Effects.aims.get(id)==Effects.Aim.GRAVE){
                var corpse=h.spawn(EntityType.PIG,2,2,3);corpse.addTag("zkmagic.ORC");corpse.kill();
            }
            if(id.equals("hunter")){
                Elf.nodes.stream().filter(n->n.x.c==caster).toList().forEach(Prop::remove);
                var n=new Cast(caster,caster,"polar",spells.get("polar").defaults());
                Elf.node(n,origin);Elf.node(n,origin.add(2,0,0));Elf.node(n,origin.add(0,0,2));
            }
            h.assertTrue(a.effect().apply(caster,target,a.defaults()),"effect "+id);
        }
        h.runAfterDelay(5,()->{board.removePlayerTeam(team);h.succeed();});
    }
    @GameTest(template=EMPTY_STRUCTURE,batch="effectsHUMAN")
    public void effectsHUMAN(GameTestHelper h){schoolEffects(h,HUMAN);}
    @GameTest(template=EMPTY_STRUCTURE,batch="effectsELF")
    public void effectsELF(GameTestHelper h){schoolEffects(h,ELF);}
    @GameTest(template=EMPTY_STRUCTURE,batch="effectsDEMON")
    public void effectsDEMON(GameTestHelper h){schoolEffects(h,DEMON);}
    @GameTest(template=EMPTY_STRUCTURE,batch="effectsDWARF")
    public void effectsDWARF(GameTestHelper h){schoolEffects(h,DWARF);}
    @GameTest(template=EMPTY_STRUCTURE,batch="effectsUNDEAD")
    public void effectsUNDEAD(GameTestHelper h){schoolEffects(h,UNDEAD);}
    @GameTest(template=EMPTY_STRUCTURE,batch="effectsATLANTEAN")
    public void effectsATLANTEAN(GameTestHelper h){schoolEffects(h,ATLANTEAN);}
    @GameTest(template=EMPTY_STRUCTURE,batch="effectsBEASTFOLK")
    public void effectsBEASTFOLK(GameTestHelper h){schoolEffects(h,BEASTFOLK);}
    @GameTest(template=EMPTY_STRUCTURE,batch="effectsORC")
    public void effectsORC(GameTestHelper h){schoolEffects(h,ORC);}

    @GameTest(template=EMPTY_STRUCTURE)
    public void door(GameTestHelper h){
        var p=player(h,HUMAN,"SmithDoor");var w=h.getLevel();
        var pos=h.absolutePos(new BlockPos(2,2,3));
        h.setBlock(2,1,3,Blocks.STONE);
        var item=new ItemStack(Items.OAK_DOOR);
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,item,n->{
            n.putString("zkSign","word");n.putInt("zkCharges",3);
        });
        var door=Blocks.OAK_DOOR.defaultBlockState();
        w.setBlock(pos,door,2);Blocks.OAK_DOOR.setPlacedBy(w,pos,door,p,item);
        var state=WorldMagic.get(w);
        h.assertTrue(state.doors.containsKey(pos),"placed");
        var saved=state.save(new net.minecraft.nbt.CompoundTag(),w.registryAccess());
        h.assertTrue(WorldMagic.load(saved,w.registryAccess()).doors.get(pos).charges()==3,"reload");
        p.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Gear.items.get("breech")));
        h.assertTrue(Casting.start(p,spells.get("word"),p,-1,false,pos),"trigger");
        h.runAfterDelay(12,()->{
            h.assertTrue(state.doors.get(pos).charges()==2,"charge");
            w.removeBlock(pos,false);
            h.assertTrue(!state.doors.containsKey(pos),"removed");h.succeed();
        });
    }
}
