package com.zkshogun.zkship.client.ship;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zkshogun.zkship.ship.ShipBlockStorage;
import com.zkshogun.zkship.ship.ShipDeckLight;
import com.zkshogun.zkship.ship.ShipEntity;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BedRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.entity.BedBlockEntity;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The head cell draws the whole bed. {@link BedRenderer} without a level paints both halves
 * facing south, and the pose turns that south toward the bed's facing so the foot lands on the next cell.
 */
final class ShipBedVisuals {
	private final Map<BlockPos, BedBlockEntity> beds = new HashMap<>();
	private final Set<BlockPos> seen = new HashSet<>();

	void render(ShipEntity ship, PoseStack poseStack, MultiBufferSource buffer, BedRenderer bedRenderer, ShipDeckLight deckLight) {
		seen.clear();
		for (ShipBlockStorage.Entry entry : ship.storage().entries()) {
			if (!(entry.state().getBlock() instanceof BedBlock) || !entry.state().hasProperty(BlockStateProperties.BED_PART)) {
				continue;
			}
			if (entry.state().getValue(BlockStateProperties.BED_PART) != BedPart.HEAD) {
				continue;
			}
			BlockPos local = entry.local();
			seen.add(local);
			BedBlockEntity bed = beds.get(local);
			if (bed == null || !bed.getBlockState().equals(entry.state())) {
				bed = new BedBlockEntity(local, entry.state());
				beds.put(local, bed);
			}
			Direction facing = entry.state().hasProperty(BlockStateProperties.HORIZONTAL_FACING)
					? entry.state().getValue(BlockStateProperties.HORIZONTAL_FACING)
					: Direction.SOUTH;
			poseStack.pushPose();
			poseStack.translate(local.getX() - 0.5, local.getY(), local.getZ() - 0.5);
			poseStack.translate(0.5, 0.0, 0.5);
			poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
			poseStack.translate(-0.5, 0.0, -0.5);
			int world = LevelRenderer.getLightColor(ship.level(), BlockPos.containing(ship.blockCenterWorld(local)));
			bedRenderer.render(bed, 0.0F, poseStack, buffer, ShipHullMesh.combine(world, deckLight.blockLight(local)), OverlayTexture.NO_OVERLAY);
			poseStack.popPose();
		}
		beds.keySet().retainAll(seen);
	}
}
