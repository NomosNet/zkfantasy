package com.zkmagic;

import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import java.io.*;
import java.util.*;

final class FocusRenderer {
    private record Part(String name,float[] lo,float[] hi,float[][] uv) {}
    private static final Map<String,Part[]> models=new HashMap<>();
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("zkmagic",path);}
    static void init(){
        Gear.items.forEach((key,item)->{
            if(key.endsWith("_book")||key.endsWith("_staff"))
                BuiltinItemRendererRegistry.INSTANCE.register(item,(stack,ctx,pose,buffers,light,overlay)->
                    render(key,stack,ctx,pose,buffers,light,overlay));
        });
    }
    private static Part[] load(String key){
        try(var in=Minecraft.getInstance().getResourceManager().openAsReader(id("focus/"+key+".json"))){
            return new Gson().fromJson(in,Part[].class);
        }catch(IOException ex){throw new UncheckedIOException(ex);}
    }
    // Corner bits encode high X, Y, Z. UV order matches the exported Blockbench faces.
    private static final int[][] corners={{3,2,0,1},{6,7,5,4},{7,3,1,5},{2,6,4,0},{6,2,3,7},{0,4,5,1}};
    private static final int[][] normals={{0,0,-1},{0,0,1},{1,0,0},{-1,0,0},{0,1,0},{0,-1,0}};
    private static void face(VertexConsumer out,PoseStack.Pose pose,int f,float[] lo,float[] hi,float[] uv,int light,int overlay){
        int[] normal=normals[f];
        for(int i=3;i>=0;i--){
            int bit=corners[f][i];
            out.addVertex(pose.pose(),(bit&1)==0?lo[0]:hi[0],(bit&2)==0?lo[1]:hi[1],(bit&4)==0?lo[2]:hi[2])
                .setColor(-1).setUv(uv[i==1||i==2?2:0]/128,uv[i>=2?3:1]/128)
                .setOverlay(overlay).setLight(light).setNormal(pose,normal[0],normal[1],normal[2]);
        }
    }
    private static void render(String key,ItemStack stack,ItemDisplayContext ctx,PoseStack p,MultiBufferSource buffers,int light,int overlay){
        boolean book=key.endsWith("_book"),gui=ctx==ItemDisplayContext.GUI;
        var mc=Minecraft.getInstance();
        var tag=stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();
        float t=0;
        if(book&&!gui&&mc.level!=null&&ctx.name().contains("HAND")){
            long now=mc.level.getGameTime();
            float age=now-tag.getLong("zkAt")+mc.getTimer().getGameTimeDeltaPartialTick(false);
            if(now-tag.getLong("zkSeen")<20)
                t=Math.clamp(tag.getFloat("zkFrom")+age*(tag.getBoolean("zkOpen")?.2f:-.25f),0f,1f);
        }
        t=t*t*(3-2*t);
        p.pushPose();
        p.translate(.5,.5,.5);
        p.mulPose(Axis.YP.rotationDegrees(gui?165:180));
        float scale=gui?(book?.105f:.029f):ctx.firstPerson()?(book?.055f:.047f):.0625f;
        p.scale(scale,scale,scale);
        if(book){
            p.translate(0,t*1.25,0);
            p.mulPose(Axis.XP.rotationDegrees(18*t));
            p.translate(3*(1-t),-4,0);
            p.mulPose(Axis.YP.rotationDegrees(90*(1-t)));
        }else p.translate(0,gui?-15:-10,0);
        var skin=RenderType.entityCutoutNoCull(id("textures/item/"+key+".png"));
        for(var part:models.computeIfAbsent(key,FocusRenderer::load)){
            p.pushPose();
            boolean left=part.name.startsWith("left");
            if(book&&!part.name.equals("spine")){
                float sign=left?1:-1;
                p.translate(.8*sign,0,0);
                p.mulPose(Axis.YP.rotationDegrees(sign*(90-83*t)));
                p.translate(-.8*sign,0,0);
            }
            var out=buffers.getBuffer(skin);
            for(int f=0;f<6;f++)if(part.uv[f]!=null)face(out,p.last(),f,part.lo,part.hi,part.uv[f],light,overlay);
            if(t>0&&part.name.endsWith("_pages")&&!key.equals("dwarf_book")){
                for(int slot=0;slot<4;slot++){
                    int i=slot+(left?0:4);
                    if((tag.getInt("zkMask")&(1<<i))==0)continue;
                    float x=part.hi[0]-(slot%2==0?.28f:2.96f),y=part.hi[1]-(slot<2?.92f:4.23f);
                    var rune=id("textures/rune/"+key.substring(0,key.indexOf('_'))+(i+1)+".png");
                    face(buffers.getBuffer(RenderType.entityCutoutNoCull(rune)),p.last(),0,
                        new float[]{x-2.46f,y-2.46f,-.79f},new float[]{x,y,-.79f},new float[]{0,0,128,128},light,overlay);
                }
            }
            p.popPose();
        }
        p.popPose();
    }
}
