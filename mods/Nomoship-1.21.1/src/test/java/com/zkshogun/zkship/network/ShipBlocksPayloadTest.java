package com.zkshogun.zkship.network;

import com.zkshogun.zkship.ship.MinecraftBoot;
import com.zkshogun.zkship.ship.ShipBlockApplier;
import com.zkshogun.zkship.ship.ShipBlockStorage;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShipBlocksPayloadTest {
	@BeforeAll
	static void boot() {
		MinecraftBoot.ensure();
	}

	@Test
	void deltaRoundTripKeepsUpsertAndRemoval() {
		CompoundTag tag = new CompoundTag();
		tag.putInt("Recoil", 3);
		ShipBlockStorage storage = new ShipBlockStorage();
		BlockPos kept = new BlockPos(1, 2, 3);
		BlockPos gone = new BlockPos(-4, 0, 5);
		storage.put(kept, Blocks.OAK_PLANKS.defaultBlockState(), tag);
		storage.put(gone, Blocks.STONE.defaultBlockState(), null);
		storage.remove(gone);
		List<ShipBlockStorage.Entry> changed = new ArrayList<>();
		List<BlockPos> removed = new ArrayList<>();
		storage.drainSync(changed, removed);
		List<ShipBlocksPayload> packets = ShipBlocksPayload.delta(9, changed, removed, registries());
		assertEquals(1, packets.size());

		RegistryFriendlyByteBuf buf = buffer();
		ShipBlocksPayload.CODEC.encode(buf, packets.get(0));
		ShipBlocksPayload decoded = ShipBlocksPayload.CODEC.decode(buf);

		assertEquals(9, decoded.entityId());
		assertEquals(0, decoded.flags());
		assertEquals(1, changed.size());
		assertEquals(1, removed.size());
		assertEquals(2, decoded.changes().size());
		ShipBlocksPayload.Change upsert = decoded.changes().get(0);
		assertFalse(upsert.removed());
		assertEquals(kept, upsert.local());
		assertEquals(Blocks.OAK_PLANKS.defaultBlockState(), upsert.state());
		assertEquals(3, upsert.blockEntity().getInt("Recoil"));
		ShipBlocksPayload.Change removal = decoded.changes().get(1);
		assertTrue(removal.removed());
		assertEquals(gone, removal.local());
		assertNull(removal.state());
		buf.release();
	}

	@Test
	void snapshotSplitsAtEntryLimit() {
		ShipBlockStorage storage = new ShipBlockStorage();
		for (int i = 0; i < 100; i++) {
			storage.put(new BlockPos(i, 0, 0), Blocks.OAK_PLANKS.defaultBlockState(), null);
		}
		List<ShipBlocksPayload> parts = ShipBlocksPayload.snapshot(1, storage.entries(), registries());
		assertEquals(3, parts.size());
		assertEquals(48, parts.get(0).changes().size());
		assertEquals(48, parts.get(1).changes().size());
		assertEquals(4, parts.get(2).changes().size());
		assertTrue(parts.get(0).snapshot());
		assertTrue(parts.get(0).clear());
		assertFalse(parts.get(0).end());
		assertTrue(parts.get(1).snapshot());
		assertFalse(parts.get(1).clear());
		assertFalse(parts.get(1).end());
		assertTrue(parts.get(2).snapshot());
		assertFalse(parts.get(2).clear());
		assertTrue(parts.get(2).end());
	}

	@Test
	void readRejectsCountAboveLimitBeforeEntries() {
		RegistryFriendlyByteBuf buf = buffer();
		buf.writeVarInt(3);
		buf.writeByte(0);
		buf.writeVarInt(ShipBlocksPayload.MAX_PACKET_ENTRIES + 1);
		buf.writeByte(0x7F);
		assertThrows(DecoderException.class, () -> ShipBlocksPayload.CODEC.decode(buf));
		assertEquals(0x7F, buf.readUnsignedByte());
		buf.release();
	}

	@Test
	void deltaWaitsForSnapshotThenEditsStorage() {
		ShipBlockStorage storage = new ShipBlockStorage();
		BlockPos keep = new BlockPos(1, 0, 0);
		BlockPos drop = new BlockPos(2, 0, 0);
		ShipBlocksPayload delta = new ShipBlocksPayload(1, 0, List.of(
				ShipBlocksPayload.Change.upsert(new ShipBlockStorage.Entry(keep, Blocks.STONE.defaultBlockState(), null)),
				ShipBlocksPayload.Change.removed(drop)));
		ShipBlockApplier.Result ignored = ShipBlockApplier.apply(storage, delta, false, pos -> {
		}, () -> {
		});
		assertTrue(ignored.requestSnapshot());
		assertFalse(ignored.ready());
		assertEquals(0, storage.size());

		ShipBlocksPayload snapshot = new ShipBlocksPayload(
				1,
				ShipBlocksPayload.SNAPSHOT | ShipBlocksPayload.CLEAR | ShipBlocksPayload.END,
				List.of(
						ShipBlocksPayload.Change.upsert(new ShipBlockStorage.Entry(keep, Blocks.OAK_PLANKS.defaultBlockState(), null)),
						ShipBlocksPayload.Change.upsert(new ShipBlockStorage.Entry(drop, Blocks.OAK_PLANKS.defaultBlockState(), null))));
		ShipBlockApplier.Result ready = ShipBlockApplier.apply(storage, snapshot, false, pos -> {
		}, () -> {
		});
		assertTrue(ready.ready());
		assertFalse(ready.requestSnapshot());
		assertEquals(Blocks.OAK_PLANKS.defaultBlockState(), storage.stateAt(keep));
		assertEquals(Blocks.OAK_PLANKS.defaultBlockState(), storage.stateAt(drop));

		ShipBlockApplier.Result applied = ShipBlockApplier.apply(storage, delta, true, pos -> {
		}, () -> {
		});
		assertTrue(applied.ready());
		assertFalse(applied.requestSnapshot());
		assertEquals(Blocks.STONE.defaultBlockState(), storage.stateAt(keep));
		assertNull(storage.stateAt(drop));
		assertEquals(1, storage.size());
	}

	private static RegistryAccess registries() {
		return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
	}

	private static RegistryFriendlyByteBuf buffer() {
		return new RegistryFriendlyByteBuf(Unpooled.buffer(), registries());
	}
}
