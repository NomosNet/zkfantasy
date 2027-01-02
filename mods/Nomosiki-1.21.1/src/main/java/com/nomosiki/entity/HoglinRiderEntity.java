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

/** Full-size orc cavalry on a tagged vanilla hoglin. */
public class HoglinRiderEntity extends NomosikEntity {
	public HoglinRiderEntity(EntityType<? extends HoglinRiderEntity> type, Level level) {
		super(type, level);
		this.getEntityData().set(DATA_NOMOSIK_RACE, NomosikRace.ORC.id());
	}

	@Override
	public SquadType getSquadBranchType() {
		return SquadType.HOGLIN_RIDER;
	}

	@Override
	public NomosikCulture getUnitCulture() {
		return NomosikCulture.ORC;
	}

	@Override
	public NomosikRace defaultRace() {
		return NomosikRace.ORC;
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
