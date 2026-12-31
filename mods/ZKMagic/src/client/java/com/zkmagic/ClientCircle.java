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
        r=min(112,min(width/4,(height-84)/2));
        size=max(10,r/6);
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
    private int x(int i) { return cx+(int)round(r*sin(i*PI/4)); }
    private int y(int i) { return cy-(int)round(r*cos(i*PI/4)); }

    public void mouseMoved(double mx,double my) {
        hover=-1;
        if (hypot(mx-cx,my-cy)<r*.40) last=-1;
        for (int i=0;i<8;i++) if (hypot(mx-x(i),my-y(i))<=size+3) {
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

    private void rune(GuiGraphics g,int x,int y,int n,int s,boolean lit) {
        for (int k=-s;k<=s;k++) {
            int w=min(s,s*3/2-abs(k));
            g.fill(x-w,y+k,x+w+1,y+k+1,lit?0xff344359:0xff101523);
        }
        polygon(g,x,y,s*1.07,8,1,PI/8,lit?0xffffffff:ink);
        if(n<0) return;
        int a=s*2/3, color=lit?0xffffffff:ink;
        line(g,x,y-a,x,y+a,color);
        if(n==0 || n==4) polygon(g,x,y-a/3,a*.62,4,1,0,color);
        if(n==1 || n==5) polygon(g,x,y,a*.8,6,2,PI/2,color);
        if(n==2 || n==6) {
            line(g,x-a,y-a,x,y,color);
            line(g,x+a,y-a,x,y,color);
        }
        if(n==3 || n==7) polygon(g,x,y,a,3,1,-PI/2,color);
        if(n>=4) line(g,x-a,y+a/2,x+a,y+a/2,color);
    }

    public void render(GuiGraphics g,int mx,int my,float delta) {
        g.fill(0,0,width,height,0x50040918);
        int dim=(ink&0xffffff)|0x88000000;
        double phase=(System.nanoTime()%60000000000L)*PI/30000000000L;
        polygon(g,cx,cy,r,80,1,0,ink);
        polygon(g,cx,cy,r*.91,80,1,0,dim);
        polygon(g,cx,cy,r*.73,8,race.equals("HUMAN")?2:3,phase,ink);
        polygon(g,cx,cy,r*.52,32,1,0,dim);
        for(int i=0;i<64;i++) {
            double a=i*PI/32;
            double l=i%4==0?.79:.86;
            line(g,cx+(int)(cos(a)*r*l),cy+(int)(sin(a)*r*l),
                cx+(int)(cos(a)*r*.9),cy+(int)(sin(a)*r*.9),dim);
        }
        int px=cx,py=cy;
        for(int j=0;j<sequence.length();j++) {
            int n=sequence.charAt(j)-'1';
            line(g,px,py,x(n),y(n),0xffffffff);
            px=x(n); py=y(n);
        }
        line(g,px,py,mx,my,ink);
        for(int i=0;i<8;i++) {
            boolean open=(mask&(1<<i))!=0;
            rune(g,x(i),y(i),-1,size,open&&i==hover);
            if(!open)g.setColor(.24f,.24f,.24f,1);
            g.blit(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("zkmagic","textures/rune/"+race.toLowerCase(Locale.ROOT)+(i+1)+".png"),x(i)-8,y(i)-8,0,0,16,16,16,16);
            g.setColor(1,1,1,1);
            int n=i<sequence.length()?sequence.charAt(i)-'1':-1;
            rune(g,cx-84+i*24,14,n,9,n>=0);
        }
        g.fill(cx-39,cy-11,cx+40,cy+12,0xe5091121);
        g.drawCenteredString(font,hover<0?tr(race):(mask&(1<<hover))!=0?names[hover]:tr("locked"),cx,cy-9,ink);
        g.drawCenteredString(font,spark+" ✦",cx,cy+2,0xffffffff);
        String label=sequence.isEmpty()?tr("draw"):tr("error");
        int color=sequence.isEmpty()?ink:0xffff6554;
        if(recipes.keySet().stream().anyMatch(s->s.startsWith(sequence)))color=ink;
        var a=details.get(sequence);
        if(a!=null){
            label=recipes.get(sequence);
            int cd=Integer.parseInt(a[3])-age;
            if(cd>0){label+=" · "+tr("cd")+" "+(cd+19)/20;color=0xffff6554;}
            if(Integer.parseInt(spark)<Integer.parseInt(a[2])){label+=" · "+tr("low");color=0xffff6554;}
            g.fill(cx-36,cy+13,cx-36+min(72,age*72/Integer.parseInt(a[4])),cy+15,color);
        }else if(color==ink&&!sequence.isEmpty())label=sequence;
        for(var rec:details.values())if(rec[1].equals("formula"))label=Component.translatable("zk.formula",rec[0]).getString();
        if(a!=null&&!a[1].equals("formula")&&Effects.aims.containsKey(a[1]))
            g.blit(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("zkmagic","textures/ability/"+a[1]+".png"),cx-8,cy-30,0,0,16,16,16,16);
        g.drawCenteredString(font,label,cx,height-23,color);
        g.drawCenteredString(font,tr("controls"),cx,height-11,0xffeeeeee);
    }
}
