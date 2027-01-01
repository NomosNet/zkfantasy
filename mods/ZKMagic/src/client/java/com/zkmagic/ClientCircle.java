package com.zkmagic;

import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import static java.lang.Math.*;

final class ClientCircle extends Screen {
    private final Map<String,String> recipes=new LinkedHashMap<>();
    private final String[] names;
    private final String spark;
    private final int ink;
    private final int mask;
    private final String race;
    private int age;
    private final Map<String,String[]> details=new HashMap<>();
    private String tr(String key){return Component.translatable("zk."+key).getString();}
    private void sound(net.minecraft.sounds.SoundEvent sound,float pitch){
        var player=net.minecraft.client.Minecraft.getInstance().player;
        if(player!=null)player.playSound(sound,.6f,pitch);
    }
    private String sequence="";
    private int last=-1, hover=-1, cx,cy,r,size;

    ClientCircle(String menu) {
        super(Component.translatable("zk.circle"));
        var parts=menu.split(";");
        race=parts[0];spark=parts[1];mask=Integer.parseInt(parts[2]);
        ink=0xff000000|MagicApi.School.valueOf(race).color;
        names=new String[8];
        for(int i=0;i<8;i++)names[i]=tr(race+"."+(i+1));
        sound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,1);
        for(int i=3;i<parts.length;i++){
            var entry=parts[i].split(":");
            details.put(entry[0],entry);
            recipes.put(entry[0],(entry[1].equals("formula")?entry[0]:tr(entry[1]))+" · "+entry[2]+" ✦");
        }
    }

    protected void init() {
        cx=width/2; cy=height/2;
        r=max(36,min(126,min(width*3/10,(height-72)/2)));
        size=max(6,r*14/128);
    }

    public boolean isPauseScreen() { return false; }
    public void onClose() { finish(""); }
    private void finish(String text) {
        if (minecraft.screen!=this) return;
        ClientPlayNetworking.send(new Wire(text));
        minecraft.setScreen(null);
    }
    public void tick() { age++; if (!ClientMagic.down(minecraft)) finish(sequence); }
    public boolean mouseReleased(double x,double y,int button) {
        if (button==1) finish(sequence);
        return true;
    }
    public boolean mouseClicked(double x,double y,int button) {
        if (button==0) finish("");
        return true;
    }
    private static final int[] ANGLES={0,2,4,6,1,5,7,3};
    private int radius(int i){return r*(i<4?99:i<6?67:36)/128;}
    private int x(int i) { return cx+(int)round(radius(i)*sin(ANGLES[i]*PI/4)); }
    private int y(int i) { return cy-(int)round(radius(i)*cos(ANGLES[i]*PI/4)); }

    public void mouseMoved(double mx,double my) {
        hover=-1;
        if (hypot(mx-cx,my-cy)<r*.115) last=-1;
        for (int i=0;i<8;i++) if (hypot(mx-x(i),my-y(i))<=size+1) {
            hover=i;
            if(last!=i && sequence.length()<8){
                if((mask&(1<<i))==0){sound(net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH,1);last=i;return;}
                sequence+=i+1;
                if(details.values().stream().anyMatch(a->a[1].equals("formula")))ClientPlayNetworking.send(new Wire("+"+sequence));
                if(recipes.containsKey(sequence))sound(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,1.3f);
                else if(recipes.keySet().stream().anyMatch(s->s.startsWith(sequence)))sound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_HIT,1+i*.1f);
                else sound(net.minecraft.sounds.SoundEvents.FIRE_EXTINGUISH,1);
            }
            last=i;
        }
    }

    private void line(GuiGraphics g,int x,int y,int u,int v,int color) {
        double angle=atan2(v-y,u-x);
        var pose=g.pose();
        pose.pushPose();
        pose.translate(x,y,0);
        pose.mulPose(com.mojang.math.Axis.ZP.rotation((float)angle));
        g.fill(0,0,(int)ceil(hypot(v-y,u-x)),1,color);
        pose.popPose();
    }

    private void polygon(GuiGraphics g,int x,int y,double radius,int sides,int step,double phase,int color) {
        for(int i=0;i<sides;i++) {
            double a=phase+2*PI*i/sides, b=phase+2*PI*(i+step)/sides;
            line(g,x+(int)round(radius*cos(a)),y+(int)round(radius*sin(a)),
                x+(int)round(radius*cos(b)),y+(int)round(radius*sin(b)),color);
        }
    }

    private void rune(GuiGraphics g,int x,int y,int n,int s,boolean lit,boolean open) {
        for(int k=-s;k<=s;k++){
            int w=min(s,s*3/2-abs(k));
            g.fill(x-w,y+k,x+w+1,y+k+1,lit?0xff443958:0xff101523);
        }
        int tone=n<4?ink:n<6?0xff67e7e1:0xffffb64b;
        polygon(g,x,y,s*(n<4?1.06:1.24),n<4?12:4,1,0,lit?0xffffffff:open?tone:0xff625d72);
        if(n<0)return;
        if(!open)g.setColor(.32f,.32f,.32f,1);
        int d=max(8,s*3/2);
        var icon=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("zkmagic",
            "textures/rune/"+race.toLowerCase(Locale.ROOT)+(n+1)+".png");
        g.blit(icon,x-d/2,y-d/2,d,d,0,0,21,21,21,21);
        if(!open)g.setColor(1,1,1,1);
    }

    public void render(GuiGraphics g,int mx,int my,float delta) {
        g.fill(0,0,width,height,0x50040918);
        int frame=ClientVisuals.atlasFrame(age);
        int w=r*5/4;
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        g.blit(ClientVisuals.texture(race),cx-w,cy-r,w*2,r*2,(frame%4)*320,(frame/4)*256,320,256,1280,1024);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        int px=cx,py=cy;
        for(int j=0;j<sequence.length();j++) {
            int n=sequence.charAt(j)-'1';
            line(g,px,py,x(n),y(n),0xffffffff);
            px=x(n); py=y(n);
        }
        line(g,px,py,mx,my,ink);
        for(int i=0;i<8;i++) {
            boolean open=(mask&(1<<i))!=0;
            rune(g,x(i),y(i),i,size,open&&(i==hover||sequence.indexOf('1'+i)>=0),open);
            int n=i<sequence.length()?sequence.charAt(i)-'1':-1;
            rune(g,cx-84+i*24,14,n,9,n>=0,true);
        }
        g.drawCenteredString(font,hover<0?tr(race):(mask&(1<<hover))!=0?names[hover]:tr("locked"),cx,height-35,ink);
        g.drawCenteredString(font,spark+" ✦",cx,cy-4,0xffffffff);
        String label=sequence.isEmpty()?tr("draw"):tr("error");
        int color=sequence.isEmpty()?ink:0xffff6554;
        if(recipes.keySet().stream().anyMatch(s->s.startsWith(sequence)))color=ink;
        var a=details.get(sequence);
        if(a!=null){
            label=recipes.get(sequence);
            int cd=Integer.parseInt(a[3])-age;
            if(cd>0){label+=" · "+tr("cd")+" "+(cd+19)/20;color=0xffff6554;}
            if(Integer.parseInt(spark)<Integer.parseInt(a[2])){label+=" · "+tr("low");color=0xffff6554;}
            g.fill(cx-36,height-38,cx-36+min(72,age*72/max(1,Integer.parseInt(a[4]))),height-36,color);
        }else if(color==ink&&!sequence.isEmpty())label=sequence;
        for(var rec:details.values())if(rec[1].equals("formula"))label=Component.translatable("zk.formula",rec[0]).getString();
        if(a!=null&&!a[1].equals("formula")&&Effects.aims.containsKey(a[1]))
            g.blit(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("zkmagic","textures/ability/"+a[1]+".png"),cx+102,6,0,0,16,16,16,16);
        g.drawCenteredString(font,label,cx,height-23,color);
        g.drawCenteredString(font,tr("controls"),cx,height-11,0xffeeeeee);
    }
}
