package com.zkcore.client.mixin;

import com.zkcore.client.tab.TabBannerRenderer;
import com.zkcore.client.tab.TabStats;
import com.zkcore.config.ZkcoreConfig;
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
	private boolean zkcore$pushedPose;

	@Unique
	private boolean zkcore$replacedFooter;

	@Unique
	@Nullable
	private Component zkcore$originalFooter;

	@Inject(method = "render", at = @At("HEAD"))
	private void zkcore$drawBanner(
		GuiGraphics guiGraphics,
		int width,
		Scoreboard scoreboard,
		@Nullable Objective objective,
		CallbackInfo ci
	) {
		if (!ZkcoreConfig.get().tabEnabled) {
			return;
		}

		this.zkcore$originalFooter = this.footer;
		this.zkcore$replacedFooter = true;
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
		this.zkcore$pushedPose = true;
	}

	@Inject(method = "render", at = @At("RETURN"))
	private void zkcore$popBannerPose(
		GuiGraphics guiGraphics,
		int width,
		Scoreboard scoreboard,
		@Nullable Objective objective,
		CallbackInfo ci
	) {
		if (this.zkcore$replacedFooter) {
			this.footer = this.zkcore$originalFooter;
			this.zkcore$originalFooter = null;
			this.zkcore$replacedFooter = false;
		}

		if (!this.zkcore$pushedPose) {
			return;
		}

		guiGraphics.pose().popPose();
		this.zkcore$pushedPose = false;
	}
}
