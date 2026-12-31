package com.zkmagic.mixin;
import com.zkmagic.ClientForms;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
abstract class ClientGlowMixin {
    @Inject(method="shouldEntityAppearGlowing",at=@At("HEAD"),cancellable=true)
    private void zk$highlight(Entity e,CallbackInfoReturnable<Boolean> result){
        if(ClientForms.highlighted(e))result.setReturnValue(true);
    }
}
