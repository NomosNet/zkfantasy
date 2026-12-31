package com.zkmagic.mixin;
import com.zkmagic.Combat;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(LivingEntity.class)
abstract class LivingMixin {
    @Redirect(method="actuallyHurt",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"))
    private void zk$damage(LivingEntity e,float value,DamageSource source,float amount){
        e.setHealth(Combat.health(e,source,value));
    }
    @Inject(method="jumpFromGround",at=@At("TAIL"))
    private void zk$jump(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci){
        Combat.jump((LivingEntity)(Object)this);
    }
    @ModifyVariable(method="heal",at=@At("HEAD"),argsOnly=true)
    private float zk$heal(float value){return Combat.heal((LivingEntity)(Object)this,value);}
}
