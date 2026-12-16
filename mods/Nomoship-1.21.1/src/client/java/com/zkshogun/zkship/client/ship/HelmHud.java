package com.zkshogun.zkship.client.ship;

import com.zkshogun.zkship.ship.ShipEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public final class HelmHud {
	private static final int HINT_TICKS = 80;
	private static final int LINE = 12;

	private static int watchingShip = Integer.MIN_VALUE;
	private static int hintTicks;

	private HelmHud() {
	}

	public static void tickPilot(Player player, ShipEntity ship) {
		if (watchingShip != ship.getId()) {
			watchingShip = ship.getId();
			hintTicks = HINT_TICKS;
			ship.alignPassengerLook(player);
			return;
		}
		if (hintTicks > 0) {
			hintTicks--;
		}
	}

	public static void tickAway() {
		watchingShip = Integer.MIN_VALUE;
	}

	public static void render(GuiGraphics graphics) {
		Minecraft client = Minecraft.getInstance();
		if (client.options.hideGui || client.player == null || !(client.player.getVehicle() instanceof ShipEntity ship)) {
			return;
		}
		Font font = client.font;
		int bottom = graphics.guiHeight() - 47;
		int y = bottom;
		if (hintTicks > 0) {
			y -= LINE * 2;
		}
		if (ship.helmBlockedTicks() > 0) {
			y -= LINE;
		}
		if (ship.helmBlockedTicks() > 0) {
			drawCentered(graphics, font, Component.translatable("message.zk-ship.ship_blocked"), y);
			y += LINE;
		}
		if (hintTicks > 0) {
			drawCentered(graphics, font, Component.translatable("gui.zk-ship.helm_hint_steer"), y);
			y += LINE;
			drawCentered(graphics, font, Component.translatable("gui.zk-ship.helm_hint_leave"), y);
		}
		drawCentered(graphics, font, status(ship), bottom);
	}

	private static Component status(ShipEntity ship) {
		return Component.translatable(
				"gui.zk-ship.helm_status",
				Component.translatable(wayKey(ship.inputForward())),
				Component.translatable(speedKey(ship)));
	}

	static String wayKey(float forward) {
		if (forward > 0.7F) {
			return "gui.zk-ship.helm_ahead_full";
		}
		if (forward > 0.01F) {
			return "gui.zk-ship.helm_ahead";
		}
		if (forward < -0.7F) {
			return "gui.zk-ship.helm_astern_full";
		}
		if (forward < -0.01F) {
			return "gui.zk-ship.helm_astern";
		}
		return "gui.zk-ship.helm_stop";
	}

	static String speedKey(ShipEntity ship) {
		var velocity = ship.getDeltaMovement();
		double speed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
		if (speed < 0.02) {
			return "gui.zk-ship.helm_speed_stopped";
		}
		if (speed < 0.2) {
			return "gui.zk-ship.helm_speed_slow";
		}
		return "gui.zk-ship.helm_speed_full";
	}

	private static void drawCentered(GuiGraphics graphics, Font font, Component text, int y) {
		int x = (graphics.guiWidth() - font.width(text)) / 2;
		graphics.drawString(font, text, x, y, 0xFFFFFF, true);
	}
}
