package com.zkmagic;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;
import com.zkmagic.MagicApi.Balance;

final class Settings {
    static Map<String,Balance> values = Map.of();
    private static final Map<String,Double> defaults=Map.ofEntries(
        Map.entry("combatTicks",200d),
        Map.entry("corpseTicks",600d),
        Map.entry("corpseLimit",32d),
        Map.entry("corpseRegen",4d),
        Map.entry("waterRegen",6d),
        Map.entry("stormDistance",24d),
        Map.entry("dwarfPercent",75d),
        Map.entry("wetFirePercent",50d),
        Map.entry("undeadPercent",125d),
        Map.entry("roofPercent",50d),
        Map.entry("sealPercent",75d),
        Map.entry("sealTicks",8d),
        Map.entry("debt",25d),
        Map.entry("trailDamage",2d),
        Map.entry("trapDelay",20d),
        Map.entry("harpoonDry",2d),
        Map.entry("harpoonWet",4d),
        Map.entry("saltSlow",10d),
        Map.entry("wetTicks",60d),
        Map.entry("spinPercent",32d),
        Map.entry("stepPush",2d),
        Map.entry("wedgePush",2d),
        Map.entry("forkPower",1d),
        Map.entry("forkCount",2d),
        Map.entry("tackleTicks",20d),
        Map.entry("nodeLimit",3d),
        Map.entry("trianglePeriod",40d),
        Map.entry("triangleDelay",20d),
        Map.entry("triangleRadius",1.5d),
        Map.entry("projectileSpeed",1.5d),
        Map.entry("shotRecoil",1d),
        Map.entry("shotCosine",0.78d),
        Map.entry("hitTransfer",50d),
        Map.entry("smokeRefresh",26d),
        Map.entry("HUMAN_cap",80d),
        Map.entry("HUMAN_regen",4d),
        Map.entry("HUMAN_combat",2d),
        Map.entry("ELF_cap",120d),
        Map.entry("ELF_regen",5d),
        Map.entry("ELF_combat",2d),
        Map.entry("DEMON_cap",100d),
        Map.entry("DEMON_regen",6d),
        Map.entry("DEMON_combat",3d),
        Map.entry("DWARF_cap",0d),
        Map.entry("DWARF_regen",0d),
        Map.entry("DWARF_combat",0d),
        Map.entry("UNDEAD_cap",110d),
        Map.entry("UNDEAD_regen",3d),
        Map.entry("UNDEAD_combat",2d),
        Map.entry("ATLANTEAN_cap",100d),
        Map.entry("ATLANTEAN_regen",1d),
        Map.entry("ATLANTEAN_combat",1d),
        Map.entry("BEASTFOLK_cap",70d),
        Map.entry("BEASTFOLK_regen",4d),
        Map.entry("BEASTFOLK_combat",3d),
        Map.entry("ORC_cap",60d),
        Map.entry("ORC_regen",3d),
        Map.entry("ORC_combat",2d));
    static Map<String,Double> options=defaults;
    static double value(String key){return options.get(key);}
    static int number(String key){return options.get(key).intValue();}
    static double intensity=1;
    static void load() throws java.io.IOException {
        var path = FabricLoader.getInstance().getConfigDir().resolve("zkmagic.json");
        read(path);
    }

    static void read(Path path) throws java.io.IOException {
        var gson = new GsonBuilder().setPrettyPrinting().create();
        var result = new LinkedHashMap<String,Balance>();
        MagicApi.spells.forEach((id,s) -> result.put(id,s.defaults()));
        double next=1;
        var params=new LinkedHashMap<>(defaults);
        if (Files.exists(path)) {
            var json=JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            if(json.has("_rules"))for(var e:json.remove("_rules").getAsJsonObject().entrySet()){
                String key=e.getKey();double v=e.getValue().getAsDouble();
                if(!params.containsKey(key)||!(v>=0&&v<=72000)||key.startsWith("DWARF_")&&v!=0||
                    defaults.get(key)>0&&v<.01||key.endsWith("Percent")&&v>200||
                    key.equals("nodeLimit")&&v>3||key.equals("shotCosine")&&v>1||key.equals("projectileSpeed")&&v>8||key.equals("sealPercent")&&v>100||key.equals("hitTransfer")&&v>100||key.equals("stormDistance")&&v>32||key.equals("corpseLimit")&&v>32||
                    defaults.get(key)%1==0&&v%1!=0)throw new IllegalArgumentException(key);
                params.put(key,v);
            }
            double fx=json.has("_particles")?json.remove("_particles").getAsDouble():1;
            if(!(fx>=0 && fx<=2)) throw new IllegalArgumentException("_particles");
            for(var key:json.keySet()){
                if(!result.containsKey(key))throw new IllegalArgumentException(key);
                var entry=json.getAsJsonObject(key);
                if(!entry.has("radius"))entry.addProperty("radius",result.get(key).radius());
            }
            next=fx;
            var type = new TypeToken<Map<String,Balance>>() {};
            var overrides = gson.fromJson(json,type);
            if (overrides == null) throw new IllegalArgumentException("Empty config");
            result.putAll(overrides);
        }
        result.forEach((id,b) -> {
            if (b==null || b.cost()<0 || b.cost()>params.get(MagicApi.spells.get(id).school()+"_cap") || !(b.radius()>0 && b.radius()<=32) || (Effects.high.contains(id) && b.castTicks()<40) || b.castTicks()<1 || b.castTicks()>600 ||
                b.cooldownTicks()<1 || b.cooldownTicks()>72000 || !Float.isFinite(b.power()) ||
                b.power()<0 || b.power()>100 || b.durationTicks()<1 || b.durationTicks()>72000 ||
                b.range()<1 || b.range()>64) throw new IllegalArgumentException(id);
        });
        if(!Files.exists(path)){
            var output=gson.toJsonTree(result).getAsJsonObject();
            output.add("_rules",gson.toJsonTree(params));output.addProperty("_particles",next);
            Files.writeString(path,gson.toJson(output));
        }
        options=Map.copyOf(params);
        intensity=next;
        values = Map.copyOf(result);
    }
}
