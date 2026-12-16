package com.zkshogun.nomoscity.province;

import org.jetbrains.annotations.Nullable;

public enum ProvinceReligion {
	FOLK("folk"),
	BUDDHISM("buddhism"),
	CATHOLICISM("catholicism"),
	PROTESTANTISM("protestantism");

	private final String id;

	ProvinceReligion(String id) {
		this.id = id;
	}

	public String id() {
		return this.id;
	}

	public String translationKey() {
		return "religion.nomos-city." + this.id;
	}

	public static ProvinceReligion byId(String id) {
		ProvinceReligion parsed = parse(id);
		return parsed == null ? FOLK : parsed;
	}

	public static @Nullable ProvinceReligion parse(String id) {
		if (id == null) {
			return null;
		}
		for (ProvinceReligion religion : values()) {
			if (religion.id.equals(id)) {
				return religion;
			}
		}
		return null;
	}

	public ProvinceReligion next() {
		ProvinceReligion[] values = values();
		return values[(this.ordinal() + 1) % values.length];
	}
}
