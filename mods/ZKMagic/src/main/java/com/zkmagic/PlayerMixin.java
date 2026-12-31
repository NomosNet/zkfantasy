package com.zkmagic.mixin;
import com.zkmagic.Combat;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(Player.class)
abstract class PlayerMixin {
    @Redirect(method="actuallyHurt",at=@At(value="INVOKE",target="Lnet/minecraft/world/entity/player/Player;setHealth(F)V"))
    private void zk$damage(Player e,float value,DamageSource source,float amount){
        e.setHealth(Combat.health(e,source,value));
    }
    
}
