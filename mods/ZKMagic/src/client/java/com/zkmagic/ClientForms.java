package com.zkmagic;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Skeleton;

public final class ClientForms {
    private record Form(Entity original,Entity appearance,long end){}
    private static final Map<Integer,Form> forms=new HashMap<>();
    private static final Map<Entity,Long> light=new WeakHashMap<>();
    public static boolean highlighted(Entity e){
        return light.getOrDefault(e,0L)>e.level().getGameTime();
    }
    static void update(String text){
        var level=Minecraft.getInstance().level;
        if(level==null)return;
        var a=text.split(":");
        int id=Integer.parseInt(a[1]),model=Integer.parseInt(a[2]);
        var e=level.getEntity(id);
        if(e==null)return;
        if(model==-3){light.put(e,level.getGameTime()+8);return;}
        var existing=forms.get(id);
        Entity proxy=existing!=null&&existing.original==e?existing.appearance:
            model==-1?new Wolf(EntityType.WOLF,level):model==-2?new Skeleton(EntityType.SKELETON,level):level.getEntity(model);
        if(proxy!=null&&proxy!=e)forms.put(id,new Form(e,proxy,level.getGameTime()+14));
    }
    static void tick(){
        var level=Minecraft.getInstance().level;
        light.entrySet().removeIf(entry->level==null||entry.getKey().level()!=level||entry.getValue()<=level.getGameTime());
        forms.values().removeIf(f->level==null||f.original.level()!=level||f.original.isRemoved()||level.getGameTime()>=f.end);
    }
    public static Entity appearance(Entity e){
        var f=forms.get(e.getId());
        if(f==null||f.original!=e)return e;
        var proxy=f.appearance;
        if(proxy instanceof Wolf||proxy instanceof Skeleton){
            proxy.setPos(e.position());proxy.setYRot(e.getYRot());proxy.yRotO=e.yRotO;
            proxy.tickCount=e.tickCount;
            if(e instanceof LivingEntity source&&proxy instanceof LivingEntity dest){
                dest.yBodyRot=source.yBodyRot;dest.yBodyRotO=source.yBodyRotO;
                dest.yHeadRot=source.yHeadRot;dest.yHeadRotO=source.yHeadRotO;
                if(proxy instanceof Skeleton)for(var slot:EquipmentSlot.values())if(slot!=EquipmentSlot.BODY)
                    dest.setItemSlot(slot,source.getItemBySlot(slot));
            }
        }
        return proxy;
    }
}
