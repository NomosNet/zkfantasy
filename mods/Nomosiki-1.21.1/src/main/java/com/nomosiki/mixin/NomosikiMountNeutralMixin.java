package com.nomosiki.mixin;

import com.nomosiki.entity.NomosikiHorseMount;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tagged army mounts (hoglin, spider, fungus) stay neutral to players and allied units.
 * Wild vanilla hoglins and spiders are unchanged.
 */
@Mixin(Mob.class)
public abstract class NomosikiMountNeutralMixin {
	@Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
	private void nomosiki$mountIgnoresTargets(LivingEntity target, CallbackInfo ci) {
		if (NomosikiHorseMount.isNomosikiMountEntity((Entity) (Object) this)) {
			ci.cancel();
		}
	}
}
