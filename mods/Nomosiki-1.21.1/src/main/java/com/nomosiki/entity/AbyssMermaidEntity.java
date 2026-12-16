package com.nomosiki.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * Tougher mermaid. Same squad melee kit, one texture, higher health and attack.
 */
public class AbyssMermaidEntity extends MermaidEntity {
	public AbyssMermaidEntity(EntityType<? extends AbyssMermaidEntity> type, Level level) {
		super(type, level);
	}

	public static AttributeSupplier.Builder createAttributes() {
		return NomosikEntity.createAttributes()
			.add(Attributes.MAX_HEALTH, 64.0)
			.add(Attributes.ATTACK_DAMAGE, 5.0);
	}

	@Override
	public boolean isAbyss() {
		return true;
	}
}
