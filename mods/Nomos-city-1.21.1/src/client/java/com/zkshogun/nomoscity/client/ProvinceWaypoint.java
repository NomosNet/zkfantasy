package com.zkshogun.nomoscity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

public final class ProvinceWaypoint {
	private static BlockPos pos;
	private static String dimension = "";
	private static String name = "";

	private ProvinceWaypoint() {
	}

	public static void toggle(BlockPos target, String targetDimension, String targetName) {
		if (pos != null && pos.equals(target) && dimension.equals(targetDimension)) {
			clear();
			return;
		}
		pos = target.immutable();
		dimension = targetDimension == null ? "" : targetDimension;
		name = targetName == null ? "" : targetName;
	}

	public static void clear() {
		pos = null;
		dimension = "";
		name = "";
	}

	public static boolean selected(BlockPos target, String targetDimension) {
		return pos != null && pos.equals(target) && dimension.equals(targetDimension);
	}

	public static void renderHud(GuiGraphics graphics) {
		Minecraft minecraft = Minecraft.getInstance();
		if (pos == null || minecraft.player == null || minecraft.screen != null || minecraft.level == null) {
			return;
		}
		if (!minecraft.level.dimension().location().toString().equals(dimension)) {
			return;
		}
		Player player = minecraft.player;
		double dx = pos.getX() + 0.5 - player.getX();
		double dz = pos.getZ() + 0.5 - player.getZ();
		float targetYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
		float relative = Mth.wrapDegrees(targetYaw - player.getYRot());
		double radians = Math.toRadians(relative);
		int width = minecraft.getWindow().getGuiScaledWidth();
		int height = minecraft.getWindow().getGuiScaledHeight();
		int centerX = width / 2 + (int) (Math.sin(radians) * (width / 2.0 - 28));
		int centerY = height / 2 - (int) (Math.cos(radians) * (height / 2.0 - 28));
		PoseStack pose = graphics.pose();
		pose.pushPose();
		pose.translate(centerX, centerY, 0);
		pose.mulPose(Axis.ZP.rotationDegrees(relative));
		graphics.fill(-3, -9, 3, -1, 0xFFE7D3A1);
		graphics.fill(-7, -1, 7, 3, 0xFFE7D3A1);
		pose.popPose();
		int blocks = (int) Math.sqrt(dx * dx + dz * dz);
		String label = (name.isEmpty() ? blocks + " m" : name) + " " + blocks;
		int textWidth = minecraft.font.width(label);
		int textX = Mth.clamp(centerX - textWidth / 2, 4, Math.max(4, width - textWidth - 4));
		int textY = Mth.clamp(centerY - 16, 4, Math.max(4, height - 14));
		graphics.drawString(minecraft.font, label, textX, textY, 0xFFE7D3A1, true);
	}
}
