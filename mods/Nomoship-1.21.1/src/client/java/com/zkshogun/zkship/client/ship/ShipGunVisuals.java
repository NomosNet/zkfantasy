package com.zkshogun.zkship.client.ship;

import com.mojang.blaze3d.vertex.PoseStack;
import com.zkshogun.zkship.cannon.BarrelBlock;
import com.zkshogun.zkship.cannon.BarrelBlockEntity;
import com.zkshogun.zkship.cannon.MortarBlock;
import com.zkshogun.zkship.cannon.MortarBlockEntity;
import com.zkshogun.zkship.client.cannon.BarrelRenderer;
import com.zkshogun.zkship.client.cannon.MortarRenderer;
import com.zkshogun.zkship.ship.ShipBlockStorage;
import com.zkshogun.zkship.ship.ShipEntity;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/**
 * One block entity per barrel or mortar cell. Recoil is copied from storage each frame;
 * the entity is created only when the cell is new or its block state changed.
 */
final class ShipGunVisuals {
	private final Map<BlockPos, BarrelBlockEntity> barrels = new HashMap<>();
	private final Map<BlockPos, MortarBlockEntity> mortars = new HashMap<>();
	private final Set<BlockPos> seenBarrels = new HashSet<>();
	private final Set<BlockPos> seenMortars = new HashSet<>();

	void render(ShipEntity ship, float partialTick, PoseStack poseStack, MultiBufferSource buffer, BarrelRenderer barrelRenderer, MortarRenderer mortarRenderer) {
		seenBarrels.clear();
		seenMortars.clear();
		for (ShipBlockStorage.Entry entry : ship.storage().entries()) {
			if (entry.state().getBlock() instanceof BarrelBlock) {
				renderBarrel(ship, entry, partialTick, poseStack, buffer, barrelRenderer);
			} else if (entry.state().getBlock() instanceof MortarBlock) {
				renderMortar(ship, entry, partialTick, poseStack, buffer, mortarRenderer);
			}
		}
		barrels.keySet().retainAll(seenBarrels);
		mortars.keySet().retainAll(seenMortars);
	}

	private void renderBarrel(ShipEntity ship, ShipBlockStorage.Entry entry, float partialTick, PoseStack poseStack, MultiBufferSource buffer, BarrelRenderer barrelRenderer) {
		BlockPos local = entry.local();
		seenBarrels.add(local);
		BarrelBlockEntity barrel = barrels.get(local);
		if (barrel == null || !barrel.getBlockState().equals(entry.state())) {
			barrel = new BarrelBlockEntity(local, entry.state());
			barrel.setLevel(ship.level());
			barrels.put(local, barrel);
		}
		CompoundTag tag = entry.blockEntity();
		barrel.recoil = tag == null ? 0 : tag.getInt("Recoil");
		poseStack.pushPose();
		poseStack.translate(local.getX() - 0.5, local.getY(), local.getZ() - 0.5);
		int light = LevelRenderer.getLightColor(ship.level(), BlockPos.containing(ship.blockCenterWorld(local)));
		barrelRenderer.render(barrel, partialTick, poseStack, buffer, light, OverlayTexture.NO_OVERLAY);
		poseStack.popPose();
	}

	private void renderMortar(ShipEntity ship, ShipBlockStorage.Entry entry, float partialTick, PoseStack poseStack, MultiBufferSource buffer, MortarRenderer mortarRenderer) {
		BlockPos local = entry.local();
		seenMortars.add(local);
		MortarBlockEntity mortar = mortars.get(local);
		if (mortar == null || !mortar.getBlockState().equals(entry.state())) {
			mortar = new MortarBlockEntity(local, entry.state());
			mortar.setLevel(ship.level());
			mortars.put(local, mortar);
		}
		CompoundTag tag = entry.blockEntity();
		mortar.setRecoil(tag == null ? 0 : tag.getInt("Recoil"));
		poseStack.pushPose();
		poseStack.translate(local.getX() - 0.5, local.getY(), local.getZ() - 0.5);
		int light = LevelRenderer.getLightColor(ship.level(), BlockPos.containing(ship.blockCenterWorld(local)));
		mortarRenderer.render(mortar, partialTick, poseStack, buffer, light, OverlayTexture.NO_OVERLAY);
		poseStack.popPose();
	}
}
