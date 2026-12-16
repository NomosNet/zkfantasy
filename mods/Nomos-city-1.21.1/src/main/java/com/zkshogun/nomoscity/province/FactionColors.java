package com.zkshogun.nomoscity.province;

public final class FactionColors {
	private static final int UNCLAIMED = 0x8A8A8A;
	private static final int[] PALETTE = {
		0xC45C26, 0x2F6F4E, 0x3D5A99, 0x8C3A4B, 0xB8860B, 0x4A6741, 0x6B4C9A, 0x1F6F8B
	};

	private FactionColors() {
	}

	public static int of(String faction) {
		if (faction == null || faction.isEmpty()) {
			return UNCLAIMED;
		}
		return PALETTE[Math.floorMod(faction.hashCode(), PALETTE.length)];
	}
}
