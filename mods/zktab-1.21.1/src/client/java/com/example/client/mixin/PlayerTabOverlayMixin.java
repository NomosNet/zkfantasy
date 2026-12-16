package com.example.client.mixin;

import com.example.client.TabBannerRenderer;
import com.example.client.TabStats;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerTabOverlay.class)
public class PlayerTabOverlayMixin {
	@Shadow
	@Nullable
	private Component footer;

	@Unique
	private boolean zktab$pushedPose;

	@Unique
	@Nullable
	private Component zktab$originalFooter;

	@Inject(method = "render", at = @At("HEAD"))
	private void zktab$drawBanner(
		GuiGraphics guiGraphics,
		int width,
		Scoreboard scoreboard,
		@Nullable Objective objective,
		CallbackInfo ci
	) {
		this.zktab$originalFooter = this.footer;
		Component stats = TabStats.line();
		if (this.footer == null) {
			this.footer = stats;
		} else {
			this.footer = Component.empty().append(stats).append("\n").append(this.footer);
		}

		int reservedHeight = TabBannerRenderer.draw(guiGraphics, width);
		if (reservedHeight <= 0) {
			return;
		}

		guiGraphics.pose().pushPose();
		guiGraphics.pose().translate(0.0F, reservedHeight, 0.0F);
		this.zktab$pushedPose = true;
	}

	@Inject(method = "render", at = @At("RETURN"))
	private void zktab$popBannerPose(
		GuiGraphics guiGraphics,
		int width,
		Scoreboard scoreboard,
		@Nullable Objective objective,
		CallbackInfo ci
	) {
		this.footer = this.zktab$originalFooter;
		this.zktab$originalFooter = null;

		if (!this.zktab$pushedPose) {
			return;
		}

		guiGraphics.pose().popPose();
		this.zktab$pushedPose = false;
	}
}
