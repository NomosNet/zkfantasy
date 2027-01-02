package com.nomosiki.entity;

import com.nomosiki.squad.SquadType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Orc line infantry. Steve model, player-sized hitbox. */
public class OrcNomosikEntity extends NomosikEntity {
	public OrcNomosikEntity(EntityType<? extends OrcNomosikEntity> type, Level level) {
		super(type, level);
		this.getEntityData().set(DATA_NOMOSIK_RACE, NomosikRace.ORC.id());
	}

	@Override
	public SquadType getSquadBranchType() {
		return SquadType.ORC_INFANTRY;
	}

	@Override
	public NomosikCulture getUnitCulture() {
		return NomosikCulture.ORC;
	}

	@Override
	public NomosikRace defaultRace() {
		return NomosikRace.ORC;
	}
}
