package com.zkshogun.zkship.mixin;

import com.zkshogun.zkship.cannon.ArtilleryProjectile;
import com.zkshogun.zkship.ship.ShipEntity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Explosion.class)
abstract class ShipExplosionMixin {
	@Shadow
	private Level level;

	@Inject(method = "explode", at = @At("RETURN"))
	private void zkship$damageShips(CallbackInfo ci) {
		if (this.level.isClientSide) {
			return;
		}
		Explosion explosion = (Explosion) (Object) this;
		if (explosion.getDirectSourceEntity() instanceof ArtilleryProjectile) {
			return;
		}
		float radius = explosion.radius();
		if (radius <= 0.0F) {
			return;
		}
		Vec3 center = explosion.center();
		AABB area = new AABB(center, center).inflate(radius + 1.0);
		for (ShipEntity ship : this.level.getEntitiesOfClass(ShipEntity.class, area)) {
			ship.damageAround(center, radius, true);
		}
	}
}
