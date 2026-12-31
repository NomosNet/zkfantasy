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

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionResultHolder;

final class Gear {
    static final Map<String,Item> items=new LinkedHashMap<>();
    static void add(String id,int count){
        items.put(id,Registry.register(BuiltInRegistries.ITEM,ResourceLocation.fromNamespaceAndPath("zkmagic",id),new Item(new Item.Properties().stacksTo(count))));
    }
    static void init(){
        add("charge",64);add("plate",1);
        for(var a:spells.values())if(a.school()==DWARF)add(a.id(),1);
        net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((p,level,hand,hit)->{
            if(hand!=net.minecraft.world.InteractionHand.MAIN_HAND||!p.isShiftKeyDown()||p.isSpectator()||
                !p.getMainHandItem().is(items.get("breech"))||
                !(level.getBlockState(hit.getBlockPos()).getBlock() instanceof net.minecraft.world.level.block.DoorBlock))
                return net.minecraft.world.InteractionResult.PASS;
            if(level instanceof ServerLevel w){
                var pos=WorldMagic.base(w,hit.getBlockPos());var seal=WorldMagic.get(w).doors.get(pos);
                if(seal==null||!Casting.start(p,spells.get(seal.id()),null,-1,false,pos))Casting.hint(p,"invalid");
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        });
        UseItemCallback.EVENT.register((p,w,h)->{
            var stack=p.getItemInHand(h);
            if(!w.isClientSide&&Combat.has(p,"ancestor")&&!stack.isEmpty())return InteractionResultHolder.fail(stack);
            if(h==net.minecraft.world.InteractionHand.MAIN_HAND && items.containsValue(stack.getItem())){
                if(p instanceof ServerPlayer sp&&!p.isSpectator()){
                    String id=BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                    var a=spells.get(id);
                    if(id.equals("plate")){
                        var n=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
                        int rune=n.getInt("zkRune");
                        if(rune>=3&&rune<=7&&school(p)!=null&&school(p).name().equals(n.getString("zkSchool"))&&
                            learnRune(sp,school(p),rune)){stack.shrink(1);Casting.hint(sp,"ok");}
                        else Casting.hint(sp,"invalid");
                    }else if(id.equals("breech")&&school(p)!=DWARF){
                        a=spells.get(sign(p.getOffhandItem()));
                        if(!Casting.start(sp,a,null,-1,false))Casting.hint(sp,"invalid");
                    }else if(a!=null&&!Casting.start(sp,a,null,0,false))Casting.hint(sp,"invalid");
                }
                return InteractionResultHolder.sidedSuccess(stack,w.isClientSide);
            }
            return InteractionResultHolder.pass(stack);
        });
    }
    static String sign(ItemStack s){return s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getString("zkSign");}
    static int charges(ItemStack s){return s.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getInt("zkCharges");}
    static boolean inscribe(ServerPlayer p,String id){
        var a=spells.get(id);var plate=p.getMainHandItem();
        if(a==null||school(p)!=a.school()||school(p)==DWARF||Effects.high.contains(id)||!Casting.state(p).book.contains(id)||
            !plate.is(items.get("plate"))||!sign(plate).isEmpty())return false;
        CustomData.update(DataComponents.CUSTOM_DATA,plate,n->n.putString("zkSign",id));
        plate.set(DataComponents.CUSTOM_NAME,Component.translatable("zk."+id));return true;
    }
    static boolean forge(Cast x){
        if(!(x.c instanceof ServerPlayer p)||Casting.state(p).combat>Casting.now(p))return false;
        var target=p.getOffhandItem();
        if(target.getCount()!=1||!sign(target).isEmpty()||!(target.is(Items.SHIELD)||target.is(net.minecraft.tags.ItemTags.SWORDS)||target.is(net.minecraft.tags.ItemTags.DOORS)))return false;
        if(x.find(x.start,4,pos->x.w.getBlockState(pos).is(Blocks.BLAST_FURNACE))==null)return false;
        for(var plate:p.getInventory().items)if(plate.is(items.get("plate"))&&spells.containsKey(sign(plate))&&!Effects.high.contains(sign(plate))){
            CustomData.update(DataComponents.CUSTOM_DATA,target,n->{n.putString("zkSign",sign(plate));n.putInt("zkCharges",(int)x.power);});
            plate.shrink(1);return true;
        }
        return false;
    }
    static boolean sealed(LivingEntity e,String id){
        return e.getMainHandItem().is(items.get("breech"))&&sign(e.getOffhandItem()).equals(id)&&charges(e.getOffhandItem())>0&&!Effects.high.contains(id);
    }
    static ItemStack charge(LivingEntity e){
        if(e instanceof ServerPlayer p){
            for(var stack:p.getInventory().items)if(stack.is(items.get("charge")))return stack;
            return ItemStack.EMPTY;
        }
        return e.getOffhandItem();
    }
    static boolean ready(LivingEntity e,String id){
        return (!(e instanceof ServerPlayer)||e.getMainHandItem().is(items.get(id)))&&charge(e).is(items.get("charge"))&&
            !e.isInWaterRainOrBubble()&&!Combat.has(e,"wet")&&!nextToWater(e);
    }
    static boolean nextToWater(LivingEntity e){
        for(Direction d:Direction.values()){
            var p=e.blockPosition().relative(d);
            if(e.level().hasChunkAt(p)&&e.level().isWaterAt(p))return true;
        }
        return false;
    }
    static void spend(LivingEntity e,boolean sealed){
        if(sealed)CustomData.update(DataComponents.CUSTOM_DATA,e.getOffhandItem(),n->n.putInt("zkCharges",n.getInt("zkCharges")-1));
        else charge(e).shrink(1);
    }
}
