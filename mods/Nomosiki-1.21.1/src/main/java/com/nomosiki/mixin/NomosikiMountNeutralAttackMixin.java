package com.nomosiki.mixin;

import com.nomosiki.entity.NomosikiHorseMount;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tagged army mounts never start a melee attack. */
@Mixin(LivingEntity.class)
public abstract class NomosikiMountNeutralAttackMixin {
	@Inject(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
	private void nomosiki$mountDoesNotAttack(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
		if (NomosikiHorseMount.isNomosikiMountEntity((Entity) (Object) this)) {
			cir.setReturnValue(false);
		}
	}
}
