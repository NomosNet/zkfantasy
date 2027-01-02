package com.zkmagic;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

public final class ClientMagic implements ClientModInitializer {
    private boolean held;
    public void onInitializeClient() {
        ClientVisuals.init();
        FocusRenderer.init();
        Fx.bolts.values().forEach(type->net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry.getInstance()
            .register(type,sprites->(options,level,x,y,z,dx,dy,dz)->new ClientBolt(level,x,y,z,sprites)));
        ClientPlayNetworking.registerGlobalReceiver(Shape.ID,(shape,ctx)->{
            var level=ctx.client().level;
            if(level==null)return;
            int rgb=shape.color();
            var dust=new net.minecraft.core.particles.DustParticleOptions(
                new org.joml.Vector3f((rgb>>16)/255f,((rgb>>8)&255)/255f,(rgb&255)/255f),1);
            for(int i=0;i<shape.samples();i++){
                var p=shape.at(i);level.addParticle(dust,p.x,p.y+.12,p.z,0,0,0);
            }
        });
        ClientPlayNetworking.registerGlobalReceiver(Wire.ID,(msg,ctx) -> {
            var mc=ctx.client();
            if(msg.text().startsWith("form:")){ClientForms.update(msg.text());return;}
            if (msg.text().equals("close")) {
                if (mc.screen instanceof ClientCircle) mc.setScreen(null);
            } else if (mc.screen==null && down(mc)) mc.setScreen(new ClientCircle(msg.text()));
            else ClientPlayNetworking.send(new Wire(""));
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            ClientVisuals.tick(mc.level);
            if(Boolean.getBoolean("zkmagic.smoke")&&net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment()
                &&mc.screen!=null&&mc.getOverlay()==null){
                ClientVisuals.smoke(mc);
                System.out.println("ZKMagic client loaded "+mc.screen.getClass().getName());
                mc.stop();return;
            }
            ClientForms.tick();
            boolean pressed=down(mc);
            if (pressed && !held && mc.screen==null && mc.player!=null &&
                java.util.Arrays.stream(MagicApi.School.values()).anyMatch(r->r!=MagicApi.School.DWARF&&Gear.pair(mc.player,r)) && ClientPlayNetworking.canSend(Wire.ID))
                ClientPlayNetworking.send(new Wire("open"));
            held=pressed;
        });
    }
    static boolean down(net.minecraft.client.Minecraft mc) {
        return GLFW.glfwGetMouseButton(mc.getWindow().getWindow(),1)==GLFW.GLFW_PRESS;
    }
}
