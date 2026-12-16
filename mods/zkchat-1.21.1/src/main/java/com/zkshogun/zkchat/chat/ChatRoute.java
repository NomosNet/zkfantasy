package com.zkshogun.zkchat.chat;

import net.minecraft.server.level.ServerPlayer;

public final class ChatRoute {
	public static final double RADIUS = 100.0D;
	public static final double RADIUS_SQR = RADIUS * RADIUS;

	private static final ThreadLocal<Frame> FRAME = new ThreadLocal<>();
	private static final ThreadLocal<Boolean> BYPASS = ThreadLocal.withInitial(() -> Boolean.FALSE);

	private ChatRoute() {
	}

	public static boolean bypass() {
		return Boolean.TRUE.equals(BYPASS.get());
	}

	public static void bypass(boolean value) {
		if (value) {
			BYPASS.set(Boolean.TRUE);
		} else {
			BYPASS.remove();
		}
	}

	public static void enter(ServerPlayer sender, boolean global) {
		FRAME.set(new Frame(sender, global));
	}

	public static void exit() {
		FRAME.remove();
	}

	public static boolean allows(ServerPlayer recipient) {
		Frame frame = FRAME.get();
		if (frame == null || frame.global || recipient == frame.sender) {
			return true;
		}
		if (recipient.serverLevel() != frame.sender.serverLevel()) {
			return false;
		}
		return recipient.distanceToSqr(frame.sender) <= RADIUS_SQR;
	}

	private static final class Frame {
		private final ServerPlayer sender;
		private final boolean global;

		private Frame(ServerPlayer sender, boolean global) {
			this.sender = sender;
			this.global = global;
		}
	}
}
