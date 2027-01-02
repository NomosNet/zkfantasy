package com.nomosiki.mixin;

import com.nomosiki.entity.NomosikiHorseMount;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Army hoglins must not convert into zoglins in the Overworld.
 * Hoglin itself does not override {@code tick} in 1.21.1, so this hooks living tick.
 */
@Mixin(LivingEntity.class)
public abstract class NomosikiHoglinMountMixin {
	@Inject(method = "tick", at = @At("HEAD"))
	private void nomosiki$keepArmyHoglin(CallbackInfo ci) {
		if ((Object) this instanceof Hoglin hoglin
			&& NomosikiHorseMount.isNomosikiMountEntity((Entity) hoglin)) {
			hoglin.setImmuneToZombification(true);
		}
	}
}
