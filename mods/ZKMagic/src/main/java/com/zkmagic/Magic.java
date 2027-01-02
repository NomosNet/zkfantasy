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

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.*;
import net.minecraft.world.InteractionResult;
import static net.minecraft.commands.Commands.*;
import static com.mojang.brigadier.arguments.StringArgumentType.*;

public final class Magic implements ModInitializer {
    public void onInitialize(){
        Effects.init();
        if(FabricLoader.getInstance().isModLoaded("nomosiki")){
            try{registerRules(new Nomos());}catch(ReflectiveOperationException ex){throw new IllegalStateException("Nomosiki adapter",ex);}
        }
        FabricLoader.getInstance().getEntrypoints("zkmagic",Extension.class).forEach(Extension::register);
        frozen=true;Gear.init();Fx.init();
        PayloadTypeRegistry.playS2C().register(Shape.ID,Shape.CODEC);
        PayloadTypeRegistry.playS2C().register(Visual.ID,Visual.CODEC);
        PayloadTypeRegistry.playS2C().register(Flight.ID,Flight.CODEC);
        PayloadTypeRegistry.playC2S().register(Wire.ID,Wire.CODEC);
        PayloadTypeRegistry.playS2C().register(Wire.ID,Wire.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Wire.ID,(msg,ctx)->Casting.input(ctx.player(),msg.text()));
        ServerLifecycleEvents.SERVER_STARTING.register(server->{
            Casting.reset();
            try{Settings.load();}catch(Exception ex){throw new IllegalStateException("config/zkmagic.json",ex);}
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server->{Casting.reset();Squad.mages.clear();});
        ServerTickEvents.END_SERVER_TICK.register(server->{Casting.tick();Squad.tick();});
        ServerLivingEntityEvents.AFTER_DAMAGE.register((e,source,base,taken,blocked)->Combat.damage(e,source,taken,blocked));
        ServerLivingEntityEvents.AFTER_DEATH.register((e,src)->{Casting.interrupt(e);Graves.death(e);});
        ServerPlayerEvents.COPY_FROM.register((old,p,alive)->{
            for(var tag:old.getTags())if(tag.startsWith("zkmagic.")||tag.startsWith(Casting.PREFIX))p.addTag(tag);
        });
        ServerPlayConnectionEvents.DISCONNECT.register((h,s)->Casting.interrupt(h.player));
        ServerEntityEvents.ENTITY_LOAD.register((e,w)->{
            if(e.getTags().contains("zkprop")&&!Prop.all.containsKey(e)){e.discard();return;}
            if(e instanceof LivingEntity a&&e.getTags().contains("zk.mage"))Squad.mages.add(a);
            if(e instanceof LivingEntity a&&(a instanceof ServerPlayer||a.getTags().contains("zk.mage"))&&school(a)!=null)Casting.state(a);
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((e,w)->{
            if(e instanceof LivingEntity a){Casting.states.remove(a);Squad.mages.remove(a);}
        });
        AttackEntityCallback.EVENT.register((p,w,h,e,hit)->{
            if(w.isClientSide)return InteractionResult.PASS;
            if(Combat.has(p,"ancestor")&&!p.getMainHandItem().isEmpty())return InteractionResult.FAIL;
            var prop=Prop.all.get(e);
            if(prop==null)return InteractionResult.PASS;
            if(!p.isSpectator()&&p.distanceTo(e)<=4&&rules.allowed(p,e.blockPosition(),prop.body)&&
                (!prop.x.id.equals("bastion")||p.position().subtract(prop.x.point).dot(prop.x.dir)<0))prop.remove();
            return InteractionResult.SUCCESS;
        });
        UseEntityCallback.EVENT.register((p,w,h,e,hit)->{
            if(Prop.all.containsKey(e))return InteractionResult.FAIL;
            if(p instanceof ServerPlayer sp&&e instanceof LivingEntity mentor&&!p.isSpectator()){
                if(e.getTags().contains("zk.mentor")&&school(p)!=null&&school(p)==school(mentor)&&Casting.state(p).combat<=Casting.now(p)){
                    boolean learned=learnRune(sp,school(p),3)||learnRune(sp,school(p),4);
                    Casting.hint(p,learned?"ok":"invalid");return InteractionResult.SUCCESS;
                }
                if(e.getTags().contains("zk.mage")&&rules instanceof Nomos n&&p.getUUID().equals(n.id(mentor))&&p.isShiftKeyDown()){
                    if(!Ritual.enroll(mentor)){
                        if(mentor.removeTag("zk.save"))mentor.addTag("zk.off");
                        else if(!mentor.removeTag("zk.off"))mentor.addTag("zk.save");
                    }
                    Casting.hint(sp,"ok");return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.PASS;
        });
        CommandRegistrationCallback.EVENT.register((dispatcher,registry,env)->{
            var root=literal("zkmagic");
            for(var race:School.values())root.then(literal(race.name().toLowerCase(Locale.ROOT)).requires(src->src.hasPermission(2)).executes(ctx->{
                var p=ctx.getSource().getPlayerOrException();Casting.interrupt(p);
                for(var s:School.values())p.removeTag("zkmagic."+s);
                p.addTag("zkmagic."+race);Casting.state(p);
                p.sendSystemMessage(Component.translatable("zk."+race));return 1;
            }));
            root.then(literal("plates").requires(src->src.hasPermission(2)).executes(ctx->{
                var p=ctx.getSource().getPlayerOrException();
                if(school(p)==null||school(p)==DWARF)return 0;
                for(int i=3;i<=7;i++)p.getInventory().add(runePlate(school(p),i));
                return 1;
            }));
            root.then(literal("reload").requires(src->src.hasPermission(2)).executes(ctx->{
                try{Settings.load();}catch(Exception ex){ctx.getSource().sendFailure(Component.literal("zkmagic.json "+ex));return 0;}
                ctx.getSource().sendSuccess(()->Component.translatable("zk.reload"),false);return 1;
            }));
            for(String cmd:List.of("list","all","reset","spark","clear","devices","kit","active","minor","great","join")){
                var node=literal(cmd);
                if(!Set.of("list","minor","great","join").contains(cmd))node.requires(src->src.hasPermission(2));
                root.then(node.executes(ctx->command(ctx.getSource().getPlayerOrException(),cmd,"")));
            }
            for(String cmd:List.of("cast","info","prepare","inscribe")){
                var node=literal(cmd);
                if(cmd.equals("cast"))node.requires(src->src.hasPermission(2));
                root.then(node.then(argument("id",word()).suggests((ctx,b)->net.minecraft.commands.SharedSuggestionProvider.suggest(spells.keySet(),b))
                    .executes(ctx->command(ctx.getSource().getPlayerOrException(),cmd,getString(ctx,"id")))));
            }
            dispatcher.register(root);
        });
    }
    static int command(ServerPlayer p,String cmd,String id){
        var a=spells.get(id);
        if(!id.isEmpty()&&a==null)return 0;
        if(cmd.equals("list")||cmd.equals("info")){
            for(var v:spells.values())if(id.isEmpty()||v==a){
                var text=Component.literal(v.id()+" · "+v.recipe()+" ").append(Component.translatable("zk."+v.id()));
                if(v==a)text.append(" · ").append(Component.translatable("zk."+id+".desc")).append(" "+Settings.values.get(id));
                p.sendSystemMessage(text);
            }
            return 1;
        }
        if(school(p)==null)return 0;
        var s=Casting.state(p);
        boolean ok=true;
        switch(cmd){
            case "all"->{s.mask=255;s.operatorMode=true;for(var v:spells.values())if(v.school()==s.race)s.book.add(v.id());}
            case "reset"->{var fresh=new Casting.State(s.race);s.mask=3;s.operatorMode=false;s.book.clear();s.ready.clear();s.book.addAll(fresh.book);s.ready.addAll(fresh.ready);}
            case "spark"->s.spark=Settings.number(s.race+"_cap");
            case "clear"->s.cooldown.clear();
            case "kit"->{
                String prefix=s.race.name().toLowerCase(java.util.Locale.ROOT);
                for(String suffix:List.of("_staff","_book"))
                    p.getInventory().placeItemBackInInventory(new ItemStack(Gear.items.get(prefix+suffix)));
            }
            case "devices"->Gear.items.forEach((key,item)->{
                if(!key.endsWith("_staff")&&!key.endsWith("_book"))
                    p.getInventory().add(new ItemStack(item,key.equals("charge")?64:1));
            });
            case "cast"->ok=Casting.start(p,a,null,0,true);
            case "prepare"->{ok=s.book.contains(id)&&s.combat<=Casting.now(p)&&s.race==a.school();if(ok)s.prepare(id);}
            case "inscribe"->ok=Gear.inscribe(p,id);
            case "minor","great"->ok=Ritual.begin(p,cmd.equals("great"));
            case "join"->ok=Ritual.enroll(p);
            case "active"->{
                for(var j:Timeline.jobs)if(j.x.c==p)p.sendSystemMessage(Component.translatable("zk."+j.x.id).append(" "+(j.ticks-j.age)));
                for(var m:Combat.marks)if(m.e==p)p.sendSystemMessage(Component.translatable("zk."+m.id));
            }
        }
        s.save(p);if(!ok||!Ritual.busy(p))Casting.hint(p,ok?"ok":"invalid");return ok?1:0;
    }
}
