package com.nomosiki.entity;

import com.nomosiki.squad.SquadType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import org.jetbrains.annotations.Nullable;

/** Small goblin rider on an explosive mushroom. The charge is the weapon. */
public class SporeRiderEntity extends NomosikEntity {
	public SporeRiderEntity(EntityType<? extends SporeRiderEntity> type, Level level) {
		super(type, level);
		this.getEntityData().set(DATA_NOMOSIK_RACE, NomosikRace.ORC.id());
	}

	@Override
	public SquadType getSquadBranchType() {
		return SquadType.SPORE_RIDER;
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

	@Override
	protected boolean usesStarterGear() {
		return false;
	}

	@Nullable
	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData spawnData) {
		SpawnGroupData data = super.finalizeSpawn(level, difficulty, reason, spawnData);
		if (level instanceof ServerLevel serverLevel) {
			NomosikiHorseMount.spawnTamedMountFor(this, serverLevel);
		}
		return data;
	}
}
