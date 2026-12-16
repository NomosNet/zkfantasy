package com.zkshogun.zkship.registry;

import com.zkshogun.zkship.ZkShip;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;

public final class ModDamageTypes {
	public static final ResourceKey<DamageType> CANNON = ResourceKey.create(Registries.DAMAGE_TYPE, ZkShip.id("cannon"));

	private ModDamageTypes() {
	}
}
