package com.zkmagic;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.world.phys.Vec3;
import static com.zkmagic.MagicApi.*;

public class VerifyMagic {
    static Path root=Path.of("src/main/resources");
    static JsonObject json(String path)throws Exception{
        return JsonParser.parseString(Files.readString(root.resolve(path+".json"))).getAsJsonObject();
    }
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void image(String name)throws Exception{ image(name,16,16); }
    static void image(String name,int width,int height)throws Exception{
        var file=root.resolve("assets/zkmagic/textures/"+name+".png");
        var img=javax.imageio.ImageIO.read(file.toFile());check(img.getWidth()==width&&img.getHeight()==height,name);
    }
    static void rejects(Runnable action){
        try{action.run();throw new AssertionError("invalid input accepted");}catch(IllegalArgumentException expected){}
    }
    public static void main(String[] args)throws Exception{
        Effects.init();
        Settings.read(Path.of("balance.example.json"));
        var ru=json("assets/zkmagic/lang/ru_ru");var en=json("assets/zkmagic/lang/en_us");
        check(ru.keySet().equals(en.keySet()),"locale mismatch");
        check(School.values().length==8&&spells.size()==80&&Effects.high.size()==8,"counts");
        var example=JsonParser.parseString(Files.readString(Path.of("balance.example.json"))).getAsJsonObject();
        int runes=0;
        var devices=new ArrayList<>(List.of("charge","plate"));
        for(var school:School.values()){
            image("seal/"+school.name().toLowerCase(Locale.ROOT),1280,1024);
            var recipes=new HashSet<String>();
            var state=new Casting.State(school);
            check(state.mask==3&&state.book.size()==1&&state.ready.size()==1,"starter");
            for(var a:spells.values())if(a.school()==school){
                String id=a.id();
                check(recipes.add(a.recipe())&&a.effect()!=null&&Effects.aims.containsKey(id),id);
                check(example.has(id)&&a.defaults().equals(Settings.values.get(id)),id);
                check(ru.get("zk."+id).getAsString().equals(a.name())&&ru.has("zk."+id+".desc"),id);
                image("ability/"+id);
                try(var input=Files.newInputStream(root.resolve("assets/zkmagic/animations/"+id+".zkm"))){
                    var frames=SpellMesh.read(input).frames();
                    check(Arrays.stream(frames).skip(1).anyMatch(f->!Arrays.equals(f.vertices(),frames[0].vertices())),id+" animation");
                }
                if(school==School.DWARF){devices.add(id);check(a.defaults().cost()==0,id);}
                else check(a.recipe().matches("[1-8]{1,5}"),id);
                check(Effects.high.contains(id)==(recipes.size()==10),id);
                if(Effects.high.contains(id))check(a.defaults().castTicks()>=40,id);
            }
            check(recipes.size()==10,school.name());
            if(school==School.DWARF)continue;
            for(int i=1;i<=8;i++){
                check(ru.has("zk."+school+"."+i),"rune "+school+i);
                image("rune/"+school.name().toLowerCase(Locale.ROOT)+i,21,21);runes++;
            }
        }
        for(String id:List.of("ember","chill")){
            image("particle/"+id);
            check(json("assets/zkmagic/particles/"+id).has("textures"),id);
        }
        check(runes==56&&devices.size()==12,"assets");
        for(var id:devices){
            int size=spells.containsKey(id)?64:16;
            image("item/"+id,size,size);
            check(ru.has("item.zkmagic."+id)&&json("assets/zkmagic/models/item/"+id).has("textures"),id);
            check(json("data/zkmagic/recipe/"+id).getAsJsonObject("result").get("id").getAsString().equals("zkmagic:"+id),id);
        }
        var a=spells.get("word");rejects(()->register(a));
        rejects(()->register(new Spell("duplicate",a.school(),a.recipe(),a.name(),a.defaults(),a.effect())));
        var s=new Casting.State(School.ELF);
        check(s.knows("112")&&!s.knows("113")&&!s.prepared(spells.get("dust")),"learning");
        s.mask=255;s.spark=27;s.debt=100;s.cooldown.put("polar",900L);
        for(String id:List.of("dust","orbit","twins")){s.book.add(id);s.prepare(id);}
        check(s.ready.size()==3&&!s.ready.contains("polar"),"slots");
        var copy=new Casting.State(School.ELF);copy.decode(s.encode());
        check(copy.encode().equals(s.encode()),"persistence");
        var race=new Casting.State(School.ORC);race.decode(s.encode());
        check(race.mask==3&&race.spark==0&&!race.book.contains("polar"),"race reset");
        var u=new Vec3(4,0,0);var v=new Vec3(0,0,4);var p=new Vec3(1,0,1);
        check(Elf.inside(Vec3.ZERO,u,v,p)&&Elf.inside(Vec3.ZERO,v,u,p)&&!Elf.inside(Vec3.ZERO,u,v,u.add(v))&&
            !Elf.inside(u,u,v,p),"triangle");
        check(Cast.distance(p,Vec3.ZERO,u)==1&&Cast.distance(u.scale(2),Vec3.ZERO,u)==4,"segment");
        var circle=new Shape(0,4,Vec3.ZERO,Vec3.ZERO,4);
        check(circle.at(0).equals(u)&&circle.at(1).distanceTo(v)<.001,"ring geometry");
        var old=Settings.values;
        var bad=Path.of("build/invalid-test.json");
        for(String input:List.of("{\"word\":{\"cost\":-1}}","{\"_particles\":-1}","{\"unknown\":{}}",
            "{\"hunter\":{\"cost\":35,\"castTicks\":39,\"cooldownTicks\":60,\"power\":4,\"durationTicks\":120,\"range\":24}}")){
            Files.writeString(bad,input);
            try{Settings.read(bad);throw new AssertionError(input);}catch(IllegalArgumentException expected){}
            check(old==Settings.values,"atomic reload");
        }
        System.out.println("Verified 8 schools, 80 abilities, 56 runes, 12 items, locales, balance, state and geometry");
    }
}
