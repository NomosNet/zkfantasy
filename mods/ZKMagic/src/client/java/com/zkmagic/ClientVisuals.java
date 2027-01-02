package com.zkmagic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.mojang.logging.LogUtils;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.util.*;

final class ClientVisuals {
    private static final ResourceLocation WHITE=texture("white");
    private static final Map<String,SpellMesh> meshes=new HashMap<>();
    private static final List<Playback> active=new ArrayList<>();
    private record Segment(ClientLevel world,Flight flight,long born){}
    private static final List<Segment> segments=new ArrayList<>();
    private record Playback(ClientLevel world,Visual event,long start,int orbs) {}
    static ResourceLocation texture(String name){
        return ResourceLocation.fromNamespaceAndPath("zkmagic","textures/seal/"+name.toLowerCase(Locale.ROOT)+".png");
    }
    static int atlasFrame(long ticks){
        int frame=(int)((ticks*2/5)%30);
        return frame<=15?frame:30-frame;
    }
    static void init(){
        ClientPlayNetworking.registerGlobalReceiver(Flight.ID,(shot,ctx)->{
            var level=ctx.client().level;
            if(level==null||!Shots.directed(shot.spell()))return;
            if(segments.size()>=128)segments.removeFirst();
            segments.add(new Segment(level,shot,level.getGameTime()+1));
            if(Shots.RAYS.contains(shot.spell()))return;
            var axis=shot.to().subtract(shot.from()).normalize();
            var right=axis.cross(Math.abs(axis.y)>.9?new Vec3(1,0,0):new Vec3(0,1,0)).normalize();
            var up=axis.cross(right);
            int count=Math.clamp((int)Math.ceil(shot.from().distanceTo(shot.to())*4*shot.intensity()),1,24);
            var particle=switch(shot.spell()){
                case "ember" -> net.minecraft.core.particles.ParticleTypes.SMALL_FLAME;
                case "chill" -> net.minecraft.core.particles.ParticleTypes.SNOWFLAKE;
                default -> net.minecraft.core.particles.ParticleTypes.SPLASH;
            };
            for(int i=0;i<count;i++){
                double f=(double)i/count,a=(shot.step()+f)*2.6;
                var p=shot.from().lerp(shot.to(),f);
                var offset=right.scale(.12*Math.sin(a)).add(up.scale(.12*Math.cos(a)));
                var q=p.add(offset);
                level.addParticle(particle,q.x,q.y,q.z,0,0,0);
                var core=Fx.bolts.get(shot.spell());
                if(core!=null&&i%2==0)level.addParticle(core,p.x,p.y,p.z,0,0,0);
            }
        });
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener(){
            public ResourceLocation getFabricId(){return ResourceLocation.fromNamespaceAndPath("zkmagic","meshes");}
            public void onResourceManagerReload(ResourceManager resources){
                meshes.clear();
                resources.listResources("animations",id->id.getNamespace().equals("zkmagic")&&id.getPath().endsWith(".zkm"))
                    .forEach((id,resource)->{
                        String path=id.getPath();
                        try(var stream=resource.open()){
                            meshes.put(path.substring("animations/".length(),path.length()-4),SpellMesh.read(stream));
                        }catch(IOException e){LogUtils.getLogger().warn("Invalid ZKMagic mesh {}",id,e);}
                    });
                if(Boolean.getBoolean("zkmagic.smoke"))LogUtils.getLogger().info("ZKMagic meshes loaded: {}",meshes.size());
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(Visual.ID,(event,ctx)->{
            ClientLevel level=ctx.client().level;
            if(level==null)return;
            if(event.stage()==Visual.Stage.ORBIT_LEFT){
                for(int i=active.size()-1;i>=0;i--){
                    Playback p=active.get(i);
                    if(p.world==level&&p.event.caster()==event.caster()&&p.event.stage()==Visual.Stage.RELEASE&&p.event.spell().equals("orbit")){
                        if(event.ticks()<=0)active.remove(i);
                        else active.set(i,new Playback(level,p.event,p.start,event.ticks()));
                        break;
                    }
                }
                return;
            }
            active.removeIf(p->p.world!=level||p.event.caster()==event.caster()&&p.event.stage()!=Visual.Stage.RELEASE);
            if(event.stage()==Visual.Stage.CANCEL||event.ticks()<=0)return;
            if(active.size()>=64)active.removeFirst();
            active.add(new Playback(level,event,level.getGameTime(),2));
        });
        WorldRenderEvents.AFTER_ENTITIES.register(ClientVisuals::render);
    }
    static void tick(ClientLevel level){
        segments.removeIf(s->s.world!=level||level.getGameTime()-s.born>=(Shots.RAYS.contains(s.flight.spell())?5:3));
        active.removeIf(p->p.world!=level||level.getGameTime()-p.start>=p.event.ticks());
    }
    private static void vertex(VertexConsumer out,PoseStack.Pose pose,float x,float y,float z,int color,float u,float v){
        out.addVertex(pose.pose(),x,y,z).setColor(color).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightTexture.FULL_BRIGHT).setNormal(pose,0,1,0);
    }
    private static void submit(VertexConsumer out,PoseStack.Pose pose,SpellMesh.Frame data,int alpha,int orbs){
        var xyz=data.vertices();
        int count=data.indices().length;
        if(orbs==1)count=(count/8)*4;
        for(int k=0;k<count;k++){
            int j=data.indices()[k]*3;
            vertex(out,pose,xyz[j]/512f,xyz[j+1]/512f,xyz[j+2]/512f,
                (alpha<<24)|data.colors()[k/4],.5f,.5f);
        }
    }
    // Development launch only. Exercise the real GUI and entity vertex formats.
    static void smoke(Minecraft mc){
        var buffers=mc.renderBuffers().bufferSource();
        var gui=new net.minecraft.client.gui.GuiGraphics(mc,buffers);
        Gear.items.forEach((key,item)->{
            if(key.endsWith("_book")||key.endsWith("_staff")){
                var stack=new net.minecraft.world.item.ItemStack(item);
                if(!mc.getItemRenderer().getModel(stack,null,null,0).isCustomRenderer())
                    throw new IllegalStateException("Missing focus renderer: "+key);
                gui.renderItem(stack,0,0);
                gui.flush();
            }
        });
        for(var school:MagicApi.School.values()){
            if(school==MagicApi.School.DWARF)continue;
            var screen=new ClientCircle(school.name()+";80;255");
            screen.init(mc,mc.getWindow().getGuiScaledWidth(),mc.getWindow().getGuiScaledHeight());
            screen.render(gui,0,0,0);
            gui.flush();
        }
        var stack=new PoseStack();
        stack.translate(100,100,0);
        stack.scale(16,-16,16);
        var layer=RenderType.entityTranslucentEmissive(WHITE);
        for(String id:Effects.aims.keySet()){
            var data=Objects.requireNonNull(meshes.get(id),id).frames()[16];
            submit(buffers.getBuffer(layer),stack.last(),data,255,2);
            buffers.endBatch(layer);
        }
        LogUtils.getLogger().info("ZKMagic rendered 7 rune screens and {} models",Effects.aims.size());
    }
    private static void seal(WorldRenderContext ctx,Visual e,float size,long age){
        int frame=atlasFrame(age);
        float u=(frame%4)*.25f,v=(frame/4)*.25f;
        var pose=ctx.matrixStack().last();
        var out=ctx.consumers().getBuffer(RenderType.entityTranslucentEmissive(texture(e.school().name())));
        int tint=((int)(210*e.opacity())<<24)|0xffffff;
        float w=size*1.25f;
        vertex(out,pose,-w,0,-size,tint,u,v);
        vertex(out,pose,-w,0,size,tint,u,v+.25f);
        vertex(out,pose,w,0,size,tint,u+.25f,v+.25f);
        vertex(out,pose,w,0,-size,tint,u+.25f,v);
    }
    private static void ribbon(VertexConsumer out,PoseStack.Pose pose,Vec3 a,Vec3 b,Vec3 width,int tint){
        for(var p:new Vec3[]{a.add(width),a.subtract(width),b.subtract(width),b.add(width)})
            vertex(out,pose,(float)p.x,(float)p.y,(float)p.z,tint,.5f,.5f);
    }
    private static void wake(WorldRenderContext ctx,Flight shot,float age){
        Vec3 cam=ctx.camera().getPosition(),a=shot.from().subtract(cam);
        Vec3 b=shot.from().lerp(shot.to(),Math.min(1,age)).subtract(cam);
        if(b.lengthSqr()<.16)return;
        if(a.lengthSqr()<.16)a=a.lerp(b,Math.min(1,.4/b.length()));
        Vec3 n=a.cross(b).normalize();
        if(n.lengthSqr()<.1)n=Vec3.directionFromRotation(0,ctx.camera().getYRot()+90);
        int tint=switch(shot.spell()){
            case "ember" -> 0xff762e;
            case "chill" -> 0x70ffde;
            default -> 0x45bcff;
        };
        float fade=(1-age/3)*Math.min(1,shot.intensity());
        var buffer=ctx.consumers().getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        var pose=ctx.matrixStack().last();
        ribbon(buffer,pose,a,b,n.scale(.094*fade),((int)(135*fade)<<24)|tint);
        ribbon(buffer,pose,a,b,n.scale(.025*fade),((int)(224*fade)<<24)|0xfffacc);
    }
    private static void beam(WorldRenderContext ctx,Flight shot,float age){
        boolean star=shot.spell().equals("polar");
        Vec3 start=shot.from().subtract(ctx.camera().getPosition());
        Vec3 end=shot.to().subtract(ctx.camera().getPosition());
        Vec3 axis=end.subtract(start).normalize();
        if(start.lengthSqr()<.25)start=start.add(axis.scale(.38)).add(0,-.16,0);
        Vec3 previous=start;
        var buffer=ctx.consumers().getBuffer(RenderType.entityTranslucentEmissive(WHITE));
        var pose=ctx.matrixStack().last();
        int steps=Math.clamp((int)(start.distanceTo(end)*3),3,64);
        float fade=(1-age/5)*Math.min(1,shot.intensity());
        var right=axis.cross(Math.abs(axis.y)>.9?new Vec3(1,0,0):new Vec3(0,1,0)).normalize();
        var up=axis.cross(right);
        for(int i=1;i<=steps;i++){
            double theta=i*2.39+age*1.6;
            var next=start.lerp(end,(double)i/steps);
            if(!star&&i!=steps)next=next.add(right.scale(.14*Math.sin(theta))).add(up.scale(.12*Math.cos(theta*2)));
            var normal=previous.cross(next).normalize();
            if(normal.lengthSqr()<.1)normal=right;
            ribbon(buffer,pose,previous,next,normal.scale(.115*fade),((int)(110*fade)<<24)|(star?0xb777ff:0x416dff));
            ribbon(buffer,pose,previous,next,normal.scale(.038*fade),((int)(255*fade)<<24)|0xf1fbff);
            previous=next;
        }
    }
    private static void render(WorldRenderContext ctx){
        var stack=ctx.matrixStack();
        if((active.isEmpty()&&segments.isEmpty())||stack==null||ctx.consumers()==null)return;
        var camera=ctx.camera();
        var mc=Minecraft.getInstance();
        float partial=ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        int budget=24000;
        for(var segment:segments){
            long age=ctx.world().getGameTime()-segment.born;
            if(segment.world!=ctx.world()||age<0)continue;
            var shot=segment.flight;
            if(Shots.RAYS.contains(shot.spell())){
                if(age<5)beam(ctx,shot,age+partial);
                continue;
            }
            if(age<3)wake(ctx,shot,age+partial);
            if(age!=0)continue;
            var mesh=meshes.get(shot.spell());
            if(mesh==null)continue;
            var direction=shot.to().subtract(shot.from()).normalize();
            var pos=shot.from().lerp(shot.to(),partial).subtract(camera.getPosition());
            if(direction.lengthSqr()<.5||pos.lengthSqr()<.2)continue;
            int frame=switch(shot.spell()){case "ember"->10;case "harpoon"->4;default->16;};
            var data=mesh.frames()[frame];
            if(data.colors().length>budget)break;
            budget-=data.colors().length;
            stack.pushPose();
            stack.translate(pos.x,pos.y,pos.z);
            stack.mulPose(new org.joml.Quaternionf().rotationTo(1,0,0,(float)direction.x,(float)direction.y,(float)direction.z));
            if(!shot.spell().equals("harpoon"))stack.mulPose(Axis.XP.rotation((shot.step()+partial)*.64f));
            stack.scale(.22f,.22f,.22f);
            submit(ctx.consumers().getBuffer(RenderType.entityTranslucentEmissive(WHITE)),stack.last(),data,255,2);
            stack.popPose();
        }
        for(int i=active.size()-1;i>=0;i--){
            Playback p=active.get(i);
            if(p.world!=ctx.world())continue;
            Visual e=p.event;
            long age=p.world.getGameTime()-p.start;
            float time=(age+partial)/e.ticks();
            if(time<0||time>=1)continue;
            var target=p.world.getEntity(e.anchor());
            boolean casting=e.stage()!=Visual.Stage.RELEASE;
            if(casting&&(target==null||!target.isAlive()))continue;
            boolean first=target==camera.getEntity()&&!camera.isDetached();
            Vec3 pos=target==null?e.point():target.getPosition(partial);
            Vec3 relative=pos.subtract(camera.getPosition());
            if(relative.lengthSqr()>64*64)continue;
            if(first&&casting&&mc.screen instanceof ClientCircle)continue;
            stack.pushPose();
            stack.translate(relative.x,relative.y+.045,relative.z);
            stack.mulPose(Axis.YP.rotationDegrees(-e.yaw()));
            if(casting)seal(ctx,e,1.22f+.24f*time,age);
            var mesh=meshes.get(e.spell());
            if(mesh!=null){
                int frame=casting?(int)(time*12):Math.min(31,(int)(time*32));
                var data=mesh.frames()[frame];
                if(data.colors().length<=budget){
                    budget-=data.colors().length;
                    boolean worn=!casting&&switch(e.spell()){
                        case "orbit","judgment","liturgy","ash","shroud","salt","bubble","hunt","conductor","shell" -> true;
                        default -> false;
                    };
                    if(first&&!worn){
                        // Place self effects below the reticle, clear of the near plane.
                        var at=mc.gameRenderer.getMainCamera();
                        var dir=Vec3.directionFromRotation(at.getXRot()+15,at.getYRot());
                        stack.popPose();stack.pushPose();
                        stack.translate(dir.x*1.65,dir.y*1.65,dir.z*1.65);
                        stack.mulPose(Axis.YP.rotationDegrees(180-at.getYRot()));
                        if(casting){
                            stack.pushPose();
                            stack.mulPose(Axis.XP.rotationDegrees(90-at.getXRot()-15));
                            seal(ctx,e,.5f,age);
                            stack.popPose();
                        }
                    }else if(casting){
                        stack.translate(0,1.18,.78);
                        stack.pushPose();
                        stack.mulPose(Axis.XP.rotationDegrees(90));
                        stack.mulPose(Axis.YP.rotationDegrees(120*time));
                        seal(ctx,e,.42f+.18f*time,age);
                        stack.popPose();
                    }else stack.translate(0,worn?1:.82,0);
                    if(casting)stack.mulPose(Axis.YP.rotationDegrees(180*time));
                    float size=worn?.52f:first?.115f:casting?.16f:.34f;
                    size*=casting?.62f+.38f*time:1;
                    stack.scale(size,size,size);
                    int alpha=(int)(255*e.opacity()*Math.min(1,(1-time)*7));
                    var out=ctx.consumers().getBuffer(RenderType.entityTranslucentEmissive(WHITE));
                    submit(out,stack.last(),data,alpha,p.orbs);
                }
            }
            stack.popPose();
        }
    }
}
