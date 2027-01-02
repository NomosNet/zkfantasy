package com.nomosiki.entity;

import com.nomosiki.squad.SquadType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Small goblin infantry. Slim model, 0.4×1.2 hitbox. */
public class GoblinEntity extends NomosikEntity {
	public GoblinEntity(EntityType<? extends GoblinEntity> type, Level level) {
		super(type, level);
		this.getEntityData().set(DATA_NOMOSIK_RACE, NomosikRace.ORC.id());
	}

	@Override
	public SquadType getSquadBranchType() {
		return SquadType.GOBLIN_INFANTRY;
	}

	@Override
	public NomosikCulture getUnitCulture() {
		return NomosikCulture.ORC;
	}

	@Override
	public NomosikRace defaultRace() {
		return NomosikRace.ORC;
	}

	@Override
	public boolean isGoblin() {
		return true;
	}
}
