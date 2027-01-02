package com.nomosiki.mixin;

import com.nomosiki.entity.NomosikiHorseMount;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla hoglin and spider have no cavalry seat. Tagged army mounts get a rider height.
 */
@Mixin(Entity.class)
public abstract class NomosikiMountSeatMixin {
	@Inject(method = "getPassengerAttachmentPoint", at = @At("HEAD"), cancellable = true)
	private void nomosiki$armyMountSeat(Entity passenger, EntityDimensions dimensions, float scale, CallbackInfoReturnable<Vec3> cir) {
		Entity self = (Entity) (Object) this;
		if (!NomosikiHorseMount.isNomosikiMountEntity(self)) {
			return;
		}
		if (self.getType() == EntityType.HOGLIN) {
			cir.setReturnValue(new Vec3(0.0, 1.15, 0.0));
		} else if (self.getType() == EntityType.SPIDER) {
			cir.setReturnValue(new Vec3(0.0, 0.62, 0.0));
		}
	}
}
