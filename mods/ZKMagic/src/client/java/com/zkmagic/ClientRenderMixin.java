package com.zkmagic.mixin;
import com.zkmagic.ClientForms;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(EntityRenderDispatcher.class)
abstract class ClientRenderMixin {
    @ModifyVariable(method="render",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private Entity zk$form(Entity entity){return ClientForms.appearance(entity);}
}
