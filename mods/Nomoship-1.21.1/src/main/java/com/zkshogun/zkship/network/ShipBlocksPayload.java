package com.zkshogun.zkship.network;

import com.zkshogun.zkship.ZkShip;
import com.zkshogun.zkship.ship.ShipBlockStorage;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public record ShipBlocksPayload(int entityId, int flags, List<Change> changes) implements CustomPacketPayload {
	public static final int SNAPSHOT = 1;
	public static final int CLEAR = 2;
	public static final int END = 4;
	public static final int MAX_PACKET_ENTRIES = 48;
	public static final int MAX_PACKET_BYTES = 32 * 1024;

	public static final Type<ShipBlocksPayload> TYPE = new Type<>(ZkShip.id("ship_blocks"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ShipBlocksPayload> CODEC = StreamCodec.of(ShipBlocksPayload::write, ShipBlocksPayload::read);

	public ShipBlocksPayload {
		changes = List.copyOf(changes);
	}

	public record Change(BlockPos local, boolean removed, BlockState state, CompoundTag blockEntity) {
		public static Change upsert(ShipBlockStorage.Entry entry) {
			CompoundTag tag = entry.blockEntity() == null ? null : entry.blockEntity().copy();
			return new Change(entry.local(), false, entry.state(), tag);
		}

		public static Change removed(BlockPos local) {
			return new Change(local.immutable(), true, null, null);
		}
	}

	public boolean snapshot() {
		return (flags & SNAPSHOT) != 0;
	}

	public boolean clear() {
		return (flags & CLEAR) != 0;
	}

	public boolean end() {
		return (flags & END) != 0;
	}

	public static List<ShipBlocksPayload> snapshot(int entityId, List<ShipBlockStorage.Entry> entries, RegistryAccess registries) {
		List<Change> changes = new ArrayList<>(entries.size());
		for (ShipBlockStorage.Entry entry : entries) {
			changes.add(Change.upsert(entry));
		}
		return pack(entityId, SNAPSHOT, changes, registries);
	}

	public static List<ShipBlocksPayload> delta(int entityId, List<ShipBlockStorage.Entry> changed, List<BlockPos> removed, RegistryAccess registries) {
		List<Change> changes = new ArrayList<>(changed.size() + removed.size());
		for (ShipBlockStorage.Entry entry : changed) {
			changes.add(Change.upsert(entry));
		}
		for (BlockPos pos : removed) {
			changes.add(Change.removed(pos));
		}
		return pack(entityId, 0, changes, registries);
	}

	private static List<ShipBlocksPayload> pack(int entityId, int kindFlags, List<Change> changes, RegistryAccess registries) {
		boolean snapshot = (kindFlags & SNAPSHOT) != 0;
		if (changes.isEmpty()) {
			if (snapshot) {
				return List.of(new ShipBlocksPayload(entityId, kindFlags | CLEAR | END, List.of()));
			}
			return List.of();
		}
		int header = headerSize(entityId);
		List<List<Change>> parts = new ArrayList<>();
		List<Change> current = new ArrayList<>();
		int bytes = header;
		RegistryFriendlyByteBuf scratch = new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
		try {
			for (Change change : changes) {
				scratch.clear();
				writeChange(scratch, change);
				int entryBytes = scratch.readableBytes();
				if (!current.isEmpty() && (current.size() >= MAX_PACKET_ENTRIES || bytes + entryBytes > MAX_PACKET_BYTES)) {
					parts.add(current);
					current = new ArrayList<>();
					bytes = header;
				}
				current.add(change);
				bytes += entryBytes;
			}
		} finally {
			scratch.release();
		}
		if (!current.isEmpty()) {
			parts.add(current);
		}
		List<ShipBlocksPayload> packets = new ArrayList<>(parts.size());
		for (int i = 0; i < parts.size(); i++) {
			int partFlags = kindFlags;
			if (snapshot && i == 0) {
				partFlags |= CLEAR;
			}
			if (snapshot && i == parts.size() - 1) {
				partFlags |= END;
			}
			packets.add(new ShipBlocksPayload(entityId, partFlags, parts.get(i)));
		}
		return packets;
	}

	private static int headerSize(int entityId) {
		return varIntSize(entityId) + 1 + 1;
	}

	private static int varIntSize(int value) {
		int size = 1;
		while ((value & ~0x7F) != 0) {
			size++;
			value >>>= 7;
		}
		return size;
	}

	private static void write(RegistryFriendlyByteBuf buf, ShipBlocksPayload payload) {
		buf.writeVarInt(payload.entityId);
		buf.writeByte(payload.flags);
		buf.writeVarInt(payload.changes.size());
		for (Change change : payload.changes) {
			writeChange(buf, change);
		}
	}

	private static void writeChange(RegistryFriendlyByteBuf buf, Change change) {
		buf.writeShort(change.local().getX());
		buf.writeShort(change.local().getY());
		buf.writeShort(change.local().getZ());
		buf.writeBoolean(change.removed());
		if (change.removed()) {
			return;
		}
		buf.writeVarInt(Block.getId(change.state()));
		if (change.blockEntity() == null) {
			buf.writeBoolean(false);
		} else {
			buf.writeBoolean(true);
			buf.writeNbt(change.blockEntity());
		}
	}

	private static ShipBlocksPayload read(RegistryFriendlyByteBuf buf) {
		int entityId = buf.readVarInt();
		int flags = buf.readUnsignedByte();
		int count = buf.readVarInt();
		if (count < 0 || count > MAX_PACKET_ENTRIES) {
			throw new DecoderException("Invalid ship block count: " + count);
		}
		List<Change> changes = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			changes.add(readChange(buf));
		}
		return new ShipBlocksPayload(entityId, flags, changes);
	}

	private static Change readChange(RegistryFriendlyByteBuf buf) {
		BlockPos local = new BlockPos(buf.readShort(), buf.readShort(), buf.readShort());
		if (buf.readBoolean()) {
			return Change.removed(local);
		}
		BlockState state = Block.stateById(buf.readVarInt());
		CompoundTag tag = buf.readBoolean() ? buf.readNbt() : null;
		return new Change(local, false, state, tag);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
