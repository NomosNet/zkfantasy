package com.zkshogun.nomoscity.province;

import org.jetbrains.annotations.Nullable;

public enum RecruitType {
	ASHIGARU("ashigaru", "nomosiki:nomosik", 1, 10, null),
	ARCHER("archer", "nomosiki:archer", 1, 10, null),
	KNIGHT("knight", "nomosiki:knight", 2, 60, null),
	NOMAD("nomad", "nomosiki:nomad", 2, 60, null),
	ASHIGARU_MUSKETEER("ashigaru_musketeer", "nomosiki:ashigaru_musketeer", 2, 20, ProvinceReligion.CATHOLICISM),
	CAPTAIN("captain", "nomosiki:captain", 2, 20, null),
	SAMURAI("samurai", "nomosiki:samurai", 3, 30, null),
	SAMURAI_ARCHER("samurai_archer", "nomosiki:samurai_archer", 3, 30, null),
	SAMURAI_CAVALRY("samurai_cavalry", "nomosiki:samurai_cavalry", 4, 120, null),
	SAMURAI_ARCHER_CAVALRY("samurai_archer_cavalry", "nomosiki:samurai_archer_cavalry", 4, 120, null),
	ARTILLERIST("artillerist", "nomosiki:artillerist", 4, 40, null),
	BRITISH("british", "nomosiki:british", 4, 40, ProvinceReligion.CATHOLICISM),
	SPANISH("spanish", "nomosiki:spanish", 4, 40, ProvinceReligion.PROTESTANTISM),
	SPANISH_ARTILLERIST("spanish_artillerist", "nomosiki:spanish_artillerist", 4, 40, ProvinceReligion.PROTESTANTISM),
	MONK("monk", "nomosiki:monk", 4, 40, ProvinceReligion.BUDDHISM),
	MONK_ARCHER("monk_archer", "nomosiki:monk_archer", 4, 40, ProvinceReligion.BUDDHISM),
	NINJA("ninja", "nomosiki:ninja", 5, 50, ProvinceReligion.FOLK),
	SAMURAI_MUSKETEER("samurai_musketeer", "nomosiki:samurai_musketeer", 5, 50, ProvinceReligion.CATHOLICISM),
	BRITISH_MUSKETEER("british_musketeer", "nomosiki:british_musketeer", 5, 50, ProvinceReligion.CATHOLICISM),
	MONK_CAVALRY("monk_cavalry", "nomosiki:monk_cavalry", 5, 150, ProvinceReligion.BUDDHISM);

	private final String id;
	private final String entityId;
	private final int value;
	private final int coinCost;
	private final @Nullable ProvinceReligion requiredReligion;

	RecruitType(String id, String entityId, int value, int coinCost, @Nullable ProvinceReligion requiredReligion) {
		this.id = id;
		this.entityId = entityId;
		this.value = value;
		this.coinCost = coinCost;
		this.requiredReligion = requiredReligion;
	}

	public String id() {
		return this.id;
	}

	public String entityId() {
		return this.entityId;
	}

	public int value() {
		return this.value;
	}

	public int minLevel() {
		return this.value;
	}

	/** Hire price of one soldier, in copper coins. */
	public int coinCost() {
		return this.coinCost;
	}

	public @Nullable ProvinceReligion requiredReligion() {
		return this.requiredReligion;
	}

	public boolean religionAllows(ProvinceReligion religion) {
		return this.requiredReligion == null || this.requiredReligion == religion;
	}

	public boolean unlockedAt(int level, ProvinceReligion religion) {
		return level >= this.minLevel() && this.religionAllows(religion);
	}

	public String translationKey() {
		return "recruit.nomos-city." + this.id;
	}

	public static @Nullable RecruitType byId(String id) {
		for (RecruitType type : values()) {
			if (type.id.equals(id)) {
				return type;
			}
		}
		return null;
	}
}
