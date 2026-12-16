package com.zkshogun.zkship.ship;

import com.zkshogun.zkship.network.ShipBlocksPayload;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;

public final class ShipBlockApplier {
	public record Result(boolean ready, boolean requestSnapshot) {
	}

	private ShipBlockApplier() {
	}

	public static Result apply(ShipBlockStorage storage, ShipBlocksPayload payload, boolean ready, Consumer<BlockPos> forgetOne, Runnable forgetAll) {
		if (payload.snapshot()) {
			boolean readyNow = ready;
			if (payload.clear()) {
				forgetAll.run();
				storage.clear();
				readyNow = false;
			}
			for (ShipBlocksPayload.Change change : payload.changes()) {
				applyChange(storage, change);
			}
			if (payload.end()) {
				readyNow = true;
			}
			return new Result(readyNow, false);
		}
		if (!ready) {
			return new Result(false, true);
		}
		for (ShipBlocksPayload.Change change : payload.changes()) {
			forgetOne.accept(change.local());
			applyChange(storage, change);
		}
		return new Result(true, false);
	}

	private static void applyChange(ShipBlockStorage storage, ShipBlocksPayload.Change change) {
		if (change.removed()) {
			storage.remove(change.local());
		} else {
			storage.put(change.local(), change.state(), change.blockEntity());
		}
	}
}
