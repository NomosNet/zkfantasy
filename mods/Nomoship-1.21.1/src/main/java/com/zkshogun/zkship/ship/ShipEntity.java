package com.zkshogun.zkship.ship;

import com.zkshogun.zkship.network.ShipBlocksPayload;
import com.zkshogun.zkship.registry.ModBlocks;
import com.zkshogun.zkship.registry.ModEntities;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ShipEntity extends Entity {
	private static final EntityDataAccessor<CompoundTag> CUSHION_DATA = SynchedEntityData.defineId(ShipEntity.class, EntityDataSerializers.COMPOUND_TAG);
	private static final int INPUT_TIMEOUT_TICKS = 5;
	private static final double PILOT_CORRECTION_DISTANCE = 1.0;
	private static final float PILOT_CORRECTION_YAW = 20.0F;

	private final ShipBlockStorage storage = new ShipBlockStorage();
	private final ShipMotion motion = new ShipMotion(this);
	private final ShipInteraction interaction = new ShipInteraction(this);
	private final ShipGuns guns = new ShipGuns(this);
	private final CushionRiders cushions = new CushionRiders();
	private final Map<UUID, Vec3> pendingDismount = new HashMap<>();
	private boolean acceptingCushion;
	private static final int HELM_BLOCKED_TICKS = 40;
	private static final int MINE_TIMEOUT_TICKS = 4;
	private static final double MINE_REACH = 6.0;

	private final Map<UUID, MineProgress> mining = new HashMap<>();

	private float inputForward;
	private float inputTurn;
	private int ticksSinceInput;
	private int helmBlockedTicks;
	private boolean meshDirty = true;
	private boolean blocksReady;
	private boolean snapshotRequested;
	private static Function<ShipEntity, Boolean> snapshotRequester = ship -> false;
	private Vec3 acceptedPose = Vec3.ZERO;
	private float acceptedYaw;
	private boolean hasAcceptedPose;
	private int clientLerp;
	private double clientLerpX;
	private double clientLerpY;
	private double clientLerpZ;
	private float clientLerpYaw;

	public ShipEntity(EntityType<? extends ShipEntity> type, Level level) {
		super(type, level);
		this.noPhysics = true;
		this.setNoGravity(true);
	}

	public ShipBlockStorage storage() {
		return storage;
	}

	public void markMeshDirty() {
		meshDirty = true;
	}

	public boolean consumeMeshDirty() {
		boolean dirty = meshDirty;
		meshDirty = false;
		return dirty;
	}

	public static void setSnapshotRequester(Function<ShipEntity, Boolean> requester) {
		snapshotRequester = requester;
	}

	@Override
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
		clientLerpX = x;
		clientLerpY = y;
		clientLerpZ = z;
		clientLerpYaw = yRot;
		clientLerp = steps;
	}

	private void lerpClientMotion() {
		if (clientLerp <= 0) {
			return;
		}
		double blend = 1.0 / clientLerp;
		setPos(
				net.minecraft.util.Mth.lerp(blend, getX(), clientLerpX),
				net.minecraft.util.Mth.lerp(blend, getY(), clientLerpY),
				net.minecraft.util.Mth.lerp(blend, getZ(), clientLerpZ));
		setYRot(getYRot() + net.minecraft.util.Mth.wrapDegrees(clientLerpYaw - getYRot()) * (float) blend);
		setYHeadRot(getYRot());
		clientLerp--;
		setBoundingBox(makeBoundingBox());
	}

	public void setInput(float forward, float turn) {
		this.inputForward = clampHelm(forward);
		this.inputTurn = clampHelm(turn);
		this.ticksSinceInput = 0;
	}

	static float clampHelm(float value) {
		return net.minecraft.util.Mth.clamp(value, -1.0F, 1.0F);
	}

	public float inputForward() {
		return inputForward;
	}

	public float inputTurn() {
		return inputTurn;
	}

	public int helmBlockedTicks() {
		return helmBlockedTicks;
	}

	void noteHelmBlocked() {
		helmBlockedTicks = HELM_BLOCKED_TICKS;
	}

	private void decayHelmBlocked() {
		if (helmBlockedTicks > 0) {
			helmBlockedTicks--;
		}
	}

	public void alignPassengerLook(LivingEntity passenger) {
		float yaw = getYRot();
		passenger.setYRot(yaw);
		passenger.yRotO = yaw;
		passenger.setYHeadRot(yaw);
		passenger.yHeadRotO = yaw;
	}

	public Vec3 helmSeatWorld() {
		return localToWorld(helmSeatLocal(storage), getYRot());
	}

	static Vec3 helmSeatLocal(ShipBlockStorage storage) {
		Optional<Double> deck = ShipDeck.deckSurface(storage, 0.0, -1.0, 1.0);
		if (deck.isPresent() && !ShipDeck.bodyIntersects(storage, 0.0, -1.0, deck.get())) {
			return new Vec3(0.0, deck.get(), -1.0);
		}
		return new Vec3(0.0, 1.0, 0.0);
	}

	public boolean isAfloat() {
		return motion.isAfloat();
	}

	public boolean isStopped() {
		Vec3 velocity = getDeltaMovement();
		return velocity.x * velocity.x + velocity.z * velocity.z < 0.0004;
	}

	public void refreshHull() {
		setBoundingBox(makeBoundingBox());
	}

	public Vec3 localToWorld(Vec3 local, float yaw) {
		return position().add(ShipMath.rotate(local, yaw));
	}

	public Vec3 worldToLocal(Vec3 world, float yaw) {
		return ShipMath.inverse(world.subtract(position()), yaw);
	}

	public Vec3 blockCenterWorld(BlockPos local) {
		return localToWorld(new Vec3(local.getX(), local.getY() + 0.5, local.getZ()), getYRot());
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(CUSHION_DATA, new CompoundTag());
	}

	@Override
	public LivingEntity getControllingPassenger() {
		return pilot();
	}

	public boolean isCushionOccupied(BlockPos local) {
		return cushions.occupied(local);
	}

	public boolean mountCushion(LivingEntity rider, BlockPos local) {
		if (rider.getVehicle() == this || !cushions.mount(rider.getUUID(), local)) {
			return false;
		}
		publishCushions();
		acceptingCushion = true;
		boolean riding = rider.startRiding(this);
		acceptingCushion = false;
		if (riding) {
			return true;
		}
		cushions.dismount(rider.getUUID());
		publishCushions();
		return false;
	}

	public boolean takeHelm(Player player) {
		if (!cushions.isRider(player.getUUID()) || pilot() != null) {
			return false;
		}
		cushions.dismount(player.getUUID());
		publishCushions();
		alignPassengerLook(player);
		return true;
	}

	public boolean claimHelm(LivingEntity rider) {
		if (rider == null || !rider.isAlive() || rider.isRemoved() || rider.isPassenger() || pilot() != null) {
			return false;
		}
		if (!rider.startRiding(this)) {
			return false;
		}
		alignPassengerLook(rider);
		return true;
	}

	public void ejectCushion(BlockPos local) {
		List<Entity> leaving = new ArrayList<>();
		for (Entity passenger : getPassengers()) {
			if (local.equals(cushions.seat(passenger.getUUID()))) {
				leaving.add(passenger);
			}
		}
		for (Entity passenger : leaving) {
			passenger.stopRiding();
		}
		if (!cushions.clearCell(local).isEmpty()) {
			publishCushions();
		}
	}

	@Override
	public void tick() {
		Vec3 from = position();
		float yawFrom = getYRot();
		super.tick();
		if (level().isClientSide) {
			if (!blocksReady) {
				requestFullSnapshot();
			}
			if (isControlledByLocalInstance()) {
				reconcilePilotPrediction();
				motion.simulate();
			} else {
				lerpClientMotion();
			}
			guns.decayGunTimers();
			ShipDeck.supportPlayers(this, from, yawFrom);
			decayHelmBlocked();
			return;
		}
		restoreAuthoritativePose();
		from = position();
		yawFrom = getYRot();
		if (getControllingPassenger() == null) {
			inputForward = 0.0F;
			inputTurn = 0.0F;
			ticksSinceInput = 0;
		} else if (++ticksSinceInput > INPUT_TIMEOUT_TICKS) {
			inputForward = 0.0F;
			inputTurn = 0.0F;
		}
		motion.simulate();
		rememberAcceptedPose();
		ShipDeck.supportPlayers(this, from, yawFrom);
		guns.tickGunCooldowns();
		interaction.tickServer();
		if (getY() < level().getMinBuildHeight() - 16) {
			dropAll(BlockPos.containing(getX(), level().getMinBuildHeight(), getZ()));
			discard();
		}
		decayHelmBlocked();
	}

	private void restoreAuthoritativePose() {
		if (!hasAcceptedPose) {
			return;
		}
		setPos(acceptedPose.x, acceptedPose.y, acceptedPose.z);
		setYRot(acceptedYaw);
		setYHeadRot(acceptedYaw);
		setBoundingBox(makeBoundingBox());
	}

	private void reconcilePilotPrediction() {
		if (clientLerp <= 0) {
			return;
		}
		double dx = clientLerpX - getX();
		double dy = clientLerpY - getY();
		double dz = clientLerpZ - getZ();
		float yawError = net.minecraft.util.Mth.wrapDegrees(clientLerpYaw - getYRot());
		double limit = PILOT_CORRECTION_DISTANCE * PILOT_CORRECTION_DISTANCE;
		if (dx * dx + dy * dy + dz * dz > limit || Math.abs(yawError) > PILOT_CORRECTION_YAW) {
			setPos(clientLerpX, clientLerpY, clientLerpZ);
			setYRot(clientLerpYaw);
			setYHeadRot(clientLerpYaw);
			setBoundingBox(makeBoundingBox());
		}
		clientLerp = 0;
	}

	private void rememberAcceptedPose() {
		acceptedPose = position();
		acceptedYaw = getYRot();
		hasAcceptedPose = true;
	}

	@Override
	protected AABB makeBoundingBox() {
		if (storage == null) {
			return super.makeBoundingBox();
		}
		AABB local = storage.localBounds();
		Vec3[] corners = new Vec3[] {
				new Vec3(local.minX, local.minY, local.minZ),
				new Vec3(local.minX, local.minY, local.maxZ),
				new Vec3(local.minX, local.maxY, local.minZ),
				new Vec3(local.minX, local.maxY, local.maxZ),
				new Vec3(local.maxX, local.minY, local.minZ),
				new Vec3(local.maxX, local.minY, local.maxZ),
				new Vec3(local.maxX, local.maxY, local.minZ),
				new Vec3(local.maxX, local.maxY, local.maxZ)
		};
		double minX = Double.POSITIVE_INFINITY;
		double minY = Double.POSITIVE_INFINITY;
		double minZ = Double.POSITIVE_INFINITY;
		double maxX = Double.NEGATIVE_INFINITY;
		double maxY = Double.NEGATIVE_INFINITY;
		double maxZ = Double.NEGATIVE_INFINITY;
		for (Vec3 corner : corners) {
			Vec3 world = localToWorld(corner, getYRot());
			minX = Math.min(minX, world.x);
			minY = Math.min(minY, world.y);
			minZ = Math.min(minZ, world.z);
			maxX = Math.max(maxX, world.x);
			maxY = Math.max(maxY, world.y);
			maxZ = Math.max(maxZ, world.z);
		}
		if (minX == Double.POSITIVE_INFINITY) {
			return new AABB(getX() - 0.5, getY(), getZ() - 0.5, getX() + 0.5, getY() + 1, getZ() + 0.5);
		}
		return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
	}

	@Override
	public InteractionResult interact(Player player, InteractionHand hand) {
		if (level().isClientSide || hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.SUCCESS;
		}
		ShipRaycast.Hit hit = ShipRaycast.fromPlayer(this, player, 6.0);
		if (hit == null) {
			return InteractionResult.PASS;
		}
		if (hit.local().equals(BlockPos.ZERO) && storage.stateAt(BlockPos.ZERO) != null && storage.stateAt(BlockPos.ZERO).is(ModBlocks.HELM)) {
			if (player.isShiftKeyDown()) {
				if (player.getVehicle() == this) {
					player.stopRiding();
					return InteractionResult.CONSUME;
				}
				if (!isStopped()) {
					player.displayClientMessage(Component.translatable("message.zk-ship.ship_still_moving"), true);
					return InteractionResult.FAIL;
				}
				disassemble();
				return InteractionResult.CONSUME;
			}
			if (cushions.isRider(player.getUUID())) {
				takeHelm(player);
				return InteractionResult.CONSUME;
			}
			if (player.getVehicle() != this) {
				player.startRiding(this);
				alignPassengerLook(player);
			}
			return InteractionResult.CONSUME;
		}
		return interaction.useOrPlace(player, hand, hit);
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		return false;
	}

	public void acceptMine(ServerPlayer player, BlockPos reported) {
		if (isRemoved() || player.isSpectator()) {
			return;
		}
		ShipRaycast.Hit hit = ShipRaycast.fromPlayer(this, player, MINE_REACH);
		if (hit == null || !hit.local().equals(reported)) {
			mining.remove(player.getUUID());
			return;
		}
		BlockState state = storage.stateAt(hit.local());
		if (state == null) {
			mining.remove(player.getUUID());
			return;
		}
		if (player.getAbilities().instabuild) {
			mining.remove(player.getUUID());
			breakLocal(hit.local(), false);
			return;
		}
		BlockPos world = BlockPos.containing(blockCenterWorld(hit.local()));
		float step = ShipMining.progressPerTick(
				state.getDestroySpeed(level(), world),
				player.getDestroySpeed(state),
				player.hasCorrectToolForDrops(state));
		if (step <= 0.0F) {
			mining.remove(player.getUUID());
			return;
		}
		MineProgress session = mining.computeIfAbsent(player.getUUID(), id -> new MineProgress());
		if (session.lastTick == tickCount) {
			return;
		}
		if (!hit.local().equals(session.local) || session.lastTick < 0 || tickCount - session.lastTick > MINE_TIMEOUT_TICKS) {
			session.progress = 0.0F;
		}
		session.local = hit.local().immutable();
		session.lastTick = tickCount;
		session.progress += step;
		if (session.progress >= 1.0F) {
			mining.remove(player.getUUID());
			breakLocal(hit.local(), true);
		}
	}

	public void breakLocal(BlockPos local, boolean drop) {
		if (isRemoved() || storage.entryAt(local) == null) {
			return;
		}
		ejectCushion(local);
		interaction.forget(local);
		ShipBlockStorage.Entry removed = storage.remove(local);
		if (removed == null) {
			return;
		}
		if (drop) {
			Vec3 world = blockCenterWorld(local);
			Block.popResource(level(), BlockPos.containing(world), new ItemStack(removed.state().getBlock()));
			dropContents(removed.blockEntity(), world);
		}
		if (local.equals(BlockPos.ZERO) && removed.state().is(ModBlocks.HELM)) {
			disassembleNow();
			return;
		}
		if (storage.size() == 0) {
			discard();
			return;
		}
		refreshHull();
		ShipLamps.refresh(storage);
		syncBlocks();
	}

	public void damageAround(Vec3 worldHit, double radius, boolean drop) {
		Vec3 localHit = worldToLocal(worldHit, getYRot());
		List<BlockPos> doomed = new ArrayList<>();
		for (ShipBlockStorage.Entry entry : storage.entries()) {
			Vec3 center = new Vec3(entry.local().getX(), entry.local().getY() + 0.5, entry.local().getZ());
			if (center.distanceTo(localHit) <= radius) {
				doomed.add(entry.local());
			}
		}
		BlockPos helm = null;
		for (BlockPos pos : doomed) {
			if (pos.equals(BlockPos.ZERO) && storage.stateAt(pos) != null && storage.stateAt(pos).is(ModBlocks.HELM)) {
				helm = pos;
				continue;
			}
			breakLocal(pos, drop);
		}
		if (helm != null && !isRemoved()) {
			breakLocal(helm, drop);
		}
	}

	private void dropContents(CompoundTag tag, Vec3 world) {
		if (tag == null || !tag.contains("Items", Tag.TAG_LIST)) {
			return;
		}
		ListTag items = tag.getList("Items", Tag.TAG_COMPOUND);
		BlockPos pos = BlockPos.containing(world);
		for (Tag element : items) {
			if (element instanceof CompoundTag itemTag) {
				ItemStack.parse(registryAccess(), itemTag).ifPresent(stack -> Block.popResource(level(), pos, stack));
			}
		}
	}

	public void disassemble() {
		if (!(level() instanceof ServerLevel) || !isStopped()) {
			return;
		}
		placeHull();
	}

	private void disassembleNow() {
		if (!(level() instanceof ServerLevel) || isRemoved()) {
			return;
		}
		setDeltaMovement(Vec3.ZERO);
		placeHull();
	}

	private void placeHull() {
		if (!(level() instanceof ServerLevel server)) {
			return;
		}
		ejectPassengers();
		float yaw = ShipMath.snapYaw(getYRot());
		setYRot(yaw);
		int toWorld = ShipMath.yawQuarters(yaw);
		BlockPos origin = new BlockPos(net.minecraft.util.Mth.floor(getX()), net.minecraft.util.Mth.floor(getY()), net.minecraft.util.Mth.floor(getZ()));
		List<ShipBlockStorage.Entry> copy = new ArrayList<>(storage.entries());
		int turns = Math.floorMod(toWorld, 4);
		for (ShipBlockStorage.Entry entry : copy) {
			BlockPos world = origin.offset(ShipMath.rotateBlock(entry.local(), toWorld));
			BlockState placed = ShipMath.rotateState(entry.state(), toWorld);
			BlockState existing = server.getBlockState(world);
			boolean faithful = turns == 0 || ShipMath.rotationFaithful(entry.state());
			if (existing.canBeReplaced() && faithful) {
				server.setBlock(world, placed, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
				if (entry.blockEntity() != null) {
					BlockEntity loaded = BlockEntity.loadStatic(world, placed, entry.blockEntity(), server.registryAccess());
					if (loaded == null && placed.getBlock() instanceof net.minecraft.world.level.block.EntityBlock entityBlock) {
						loaded = entityBlock.newBlockEntity(world, placed);
						if (loaded != null) {
							loaded.loadWithComponents(entry.blockEntity(), server.registryAccess());
						}
					}
					if (loaded != null) {
						server.setBlockEntity(loaded);
					}
				}
			} else {
				Block.popResource(server, world, new ItemStack(entry.state().getBlock()));
				dropContents(entry.blockEntity(), Vec3.atCenterOf(world));
			}
		}
		discard();
	}

	private void dropAll(BlockPos pos) {
		for (ShipBlockStorage.Entry entry : storage.entries()) {
			Block.popResource(level(), pos, new ItemStack(entry.state().getBlock()));
			dropContents(entry.blockEntity(), Vec3.atCenterOf(pos));
		}
	}

	public void syncBlocks() {
		if (!(level() instanceof ServerLevel server)) {
			return;
		}
		List<ShipBlockStorage.Entry> changed = new ArrayList<>();
		List<BlockPos> removed = new ArrayList<>();
		storage.drainSync(changed, removed);
		if (changed.isEmpty() && removed.isEmpty()) {
			return;
		}
		markMeshDirty();
		List<ShipBlocksPayload> packets = ShipBlocksPayload.delta(getId(), changed, removed, registries());
		for (ServerPlayer player : server.players()) {
			if (player.distanceTo(this) < 192.0) {
				for (ShipBlocksPayload payload : packets) {
					ServerPlayNetworking.send(player, payload);
				}
			}
		}
	}

	public void sendFullSnapshot(ServerPlayer player) {
		if (!(level() instanceof ServerLevel)) {
			return;
		}
		for (ShipBlocksPayload payload : ShipBlocksPayload.snapshot(getId(), storage.entries(), registries())) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	public void applyBlockPacket(ShipBlocksPayload payload) {
		boolean readyBefore = blocksReady;
		ShipBlockApplier.Result result = ShipBlockApplier.apply(storage, payload, blocksReady, interaction::forget, interaction::forgetAll);
		blocksReady = result.ready();
		if (result.requestSnapshot()) {
			requestFullSnapshot();
			return;
		}
		if (payload.snapshot() && payload.end()) {
			snapshotRequested = false;
			refreshHull();
			markMeshDirty();
			return;
		}
		if (!payload.snapshot() && readyBefore) {
			refreshHull();
			markMeshDirty();
		}
	}

	private RegistryAccess registries() {
		if (registryAccess() instanceof RegistryAccess access) {
			return access;
		}
		throw new IllegalStateException("ship registry access");
	}

	private void requestFullSnapshot() {
		if (!level().isClientSide || blocksReady || snapshotRequested) {
			return;
		}
		if (!snapshotRequester.apply(this)) {
			return;
		}
		snapshotRequested = true;
	}

	@Override
	public void startSeenByPlayer(ServerPlayer player) {
		super.startSeenByPlayer(player);
		sendFullSnapshot(player);
	}

	@Override
	protected void positionRider(Entity passenger, MoveFunction move) {
		Vec3 local = viewRiders().seatLocal(passenger.getUUID());
		boolean cushion = local != null;
		if (!cushion) {
			local = helmSeatLocal(storage);
		}
		Vec3 seat = localToWorld(local, getYRot());
		if (cushion) {
			Vec3 attachment = passenger.getVehicleAttachmentPoint(this);
			move.accept(passenger, seat.x - attachment.x, seat.y - attachment.y, seat.z - attachment.z);
			return;
		}
		move.accept(passenger, seat.x, seat.y, seat.z);
	}

	@Override
	protected boolean canAddPassenger(Entity passenger) {
		if (acceptingCushion) {
			return true;
		}
		return pilot() == null;
	}

	@Override
	protected void removePassenger(Entity passenger) {
		boolean pilotLeaving = pilot() == passenger;
		if (level() != null && !level().isClientSide) {
			BlockPos seat = cushions.seat(passenger.getUUID());
			if (seat != null) {
				pendingDismount.put(passenger.getUUID(), localToWorld(CushionRiders.feet(seat), getYRot()));
				cushions.dismount(passenger.getUUID());
				publishCushions();
			} else if (pilotLeaving) {
				pendingDismount.put(passenger.getUUID(), localToWorld(helmSeatLocal(storage), getYRot()));
			}
			if (passenger instanceof Player player) {
				ShipDeck.trust(player);
			}
		}
		super.removePassenger(passenger);
		if (pilotLeaving) {
			inputForward = 0.0F;
			inputTurn = 0.0F;
		}
	}

	@Override
	public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
		Vec3 staged = pendingDismount.remove(passenger.getUUID());
		if (staged != null) {
			return staged;
		}
		return super.getDismountLocationForPassenger(passenger);
	}

	@Override
	public boolean isPickable() {
		return true;
	}

	@Override
	public boolean canBeCollidedWith() {
		return false;
	}

	@Override
	public boolean isAttackable() {
		return true;
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		ListTag list = new ListTag();
		for (ShipBlockStorage.Entry entry : storage.entries()) {
			CompoundTag block = new CompoundTag();
			block.putInt("x", entry.local().getX());
			block.putInt("y", entry.local().getY());
			block.putInt("z", entry.local().getZ());
			block.put("state", NbtUtils.writeBlockState(entry.state()));
			if (entry.blockEntity() != null) {
				block.put("be", entry.blockEntity());
			}
			list.add(block);
		}
		tag.put("Blocks", list);
		tag.put("Cushions", cushions.toTag());
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		interaction.forgetAll();
		storage.clear();
		ListTag list = tag.getList("Blocks", Tag.TAG_COMPOUND);
		for (Tag element : list) {
			if (!(element instanceof CompoundTag block)) {
				continue;
			}
			BlockPos local = new BlockPos(block.getInt("x"), block.getInt("y"), block.getInt("z"));
			BlockState state = NbtUtils.readBlockState(level().holderLookup(net.minecraft.core.registries.Registries.BLOCK), block.getCompound("state"));
			CompoundTag be = block.contains("be") ? block.getCompound("be") : null;
			storage.put(local, state, be);
		}
		cushions.read(tag.getCompound("Cushions"));
		publishCushions();
		refreshHull();
		markMeshDirty();
		storage.discardPendingSync();
	}

	private LivingEntity pilot() {
		CushionRiders seats = viewRiders();
		for (Entity passenger : getPassengers()) {
			if (passenger instanceof LivingEntity living && !seats.isRider(living.getUUID())) {
				return living;
			}
		}
		return null;
	}

	private CushionRiders viewRiders() {
		if (level() != null && level().isClientSide) {
			return CushionRiders.fromTag(entityData.get(CUSHION_DATA));
		}
		return cushions;
	}

	private void publishCushions() {
		entityData.set(CUSHION_DATA, cushions.toTag());
	}

	public static EntityType<ShipEntity> type() {
		return ModEntities.SHIP;
	}

	public void kickStoredBarrels(BlockPos breech, BlockState state) {
		guns.kickStoredBarrels(breech, state);
	}

	private static final class MineProgress {
		private BlockPos local = BlockPos.ZERO;
		private float progress;
		private int lastTick = -1;
	}
}
