package com.zkshogun.zkship.ship;

public final class ShipMining {
	private static final float CORRECT_TOOL_DIVISOR = 30.0F;
	private static final float WRONG_TOOL_DIVISOR = 100.0F;

	private ShipMining() {
	}

	public static float progressPerTick(float hardness, float toolSpeed, boolean correctTool) {
		if (hardness < 0.0F) {
			return 0.0F;
		}
		if (hardness == 0.0F) {
			return 1.0F;
		}
		float divisor = correctTool ? CORRECT_TOOL_DIVISOR : WRONG_TOOL_DIVISOR;
		return toolSpeed / hardness / divisor;
	}

	public static int crackStage(float progress) {
		if (progress <= 0.0F) {
			return -1;
		}
		int stage = (int) (progress * 10.0F);
		if (stage > 9) {
			return 9;
		}
		return stage;
	}
}
