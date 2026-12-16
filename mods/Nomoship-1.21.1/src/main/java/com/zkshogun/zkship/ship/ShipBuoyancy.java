package com.zkshogun.zkship.ship;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;

final class ShipBuoyancy {
	static final double BUOYANT_DISPLACEMENT = 1.5;
	static final double MIN_DRAFT = 0.2;
	static final double DRAFT_SPAN = 2.3;
	static final double WATER_ABOVE = 0.35;
	static final double WATER_BELOW = 1.5;
	static final double SPRING = 0.18;
	static final int SURFACE_SCAN = 8;

	record Draft(boolean afloat, double depth, double spring) {
	}

	private ShipBuoyancy() {
	}

	static List<BlockPos> bottomCells(ShipBlockStorage storage) {
		List<BlockPos> bottom = new ArrayList<>();
		for (ShipBlockStorage.Entry entry : storage.entries()) {
			BlockPos local = entry.local();
			if (!storage.contains(local.below())) {
				bottom.add(local);
			}
		}
		return bottom;
	}

	static int keelLocalY(List<BlockPos> bottom) {
		int min = Integer.MAX_VALUE;
		for (BlockPos cell : bottom) {
			min = Math.min(min, cell.getY());
		}
		return min == Integer.MAX_VALUE ? 0 : min;
	}

	static double support(int wet, int bottomCount) {
		if (bottomCount <= 0 || wet <= 0) {
			return 0.0;
		}
		return (double) wet / bottomCount;
	}

	static boolean keelTouchesWater(double keelY, double surface) {
		return keelY <= surface + WATER_ABOVE && keelY >= surface - WATER_BELOW;
	}

	static boolean countsAsWet(double keelY, double surface, boolean keelBlockIsWater) {
		if (keelTouchesWater(keelY, surface)) {
			return true;
		}
		// A keel already inside water stays wet below the 1.5 band, so a legal
		// draft (up to 2.5) does not drop support and sink the hull.
		return keelBlockIsWater && keelY < surface;
	}

	// Осадка: support = wet / bottomCount (0, если днища нет).
	// capacity = buoyant * 1.5 * support, load = heavy.
	// Тонет, если capacity <= 0 или load >= capacity.
	// spare = (capacity - load) / capacity.
	// draft = 0.2 + (1 - spare) * 2.3 (от 0.2 до 2.5).
	// targetY = meanSurface - draft - keelLocalY.
	// spring = (targetY - y) * 0.18 * (0.4 + 0.6 * support).
	static Draft draft(int buoyant, int heavy, double support) {
		double capacity = buoyant * BUOYANT_DISPLACEMENT * support;
		if (capacity <= 0.0 || heavy >= capacity) {
			return new Draft(false, 0.0, 0.0);
		}
		double spare = (capacity - heavy) / capacity;
		double depth = MIN_DRAFT + (1.0 - spare) * DRAFT_SPAN;
		double spring = SPRING * (0.4 + 0.6 * support);
		return new Draft(true, depth, spring);
	}

	static double targetY(double meanSurface, double depth, double keelLocalY) {
		return meanSurface - depth - keelLocalY;
	}
}
