package com.zkmagic;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;

final class ClientBolt extends TextureSheetParticle {
    ClientBolt(ClientLevel level,double x,double y,double z,SpriteSet sprites){
        super(level,x,y,z);
        pickSprite(sprites);
        lifetime=5;quadSize=.21f;hasPhysics=false;
    }
    public ParticleRenderType getRenderType(){return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;}
    public int getLightColor(float delta){return 0xf000f0;}
    public void tick(){
        super.tick();
        roll+=.2f;quadSize*=.85f;alpha*=.8f;
    }
}
