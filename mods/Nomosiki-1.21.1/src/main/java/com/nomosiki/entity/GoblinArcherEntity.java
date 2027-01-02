package com.nomosiki.entity;

import com.nomosiki.squad.SquadType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Small goblin archer. Slim model, 0.4×1.2 hitbox. */
public class GoblinArcherEntity extends ArcherEntity {
	public GoblinArcherEntity(EntityType<? extends GoblinArcherEntity> type, Level level) {
		super(type, level);
		this.getEntityData().set(DATA_NOMOSIK_RACE, NomosikRace.ORC.id());
	}

	@Override
	public SquadType getSquadBranchType() {
		return SquadType.GOBLIN_ARCHER;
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
