package com.zkshogun.nomoscity.client.screen;

import com.zkshogun.nomoscity.NomosCity;
import com.zkshogun.nomoscity.province.FactionColors;
import com.zkshogun.nomoscity.province.RecruitType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ProvinceWidgets {
	private ProvinceWidgets() {
	}

	public static String formatTime(float seconds) {
		int whole = Math.max(0, (int) seconds);
		int minutes = whole / 60;
		int rest = whole % 60;
		return minutes + ":" + (rest < 10 ? "0" : "") + rest;
	}

	public static void drawProgress(GuiGraphics graphics, int x, int y, int width, int height, float progress) {
		progress = Mth.clamp(progress, 0.0F, 1.0F);
		graphics.fill(x, y, x + width, y + height, 0xFF2A2118);
		int filled = Math.round(width * progress);
		if (filled > 0) {
			graphics.fill(x, y, x + filled, y + height, lerpColor(0xC45C26, 0x6E8F4E, progress));
		}
		graphics.renderOutline(x, y, width, height, 0xFFC4A574);
	}

	public static void drawGarrison(GuiGraphics graphics, int x, int y, int width, int height, int cap, int garrison, int pending) {
		graphics.fill(x, y, x + width, y + height, 0xFF2A2118);
		if (cap > 0) {
			int solid = Math.min(width, Math.round(width * (garrison / (float) cap)));
			int hatch = Math.min(width - solid, Math.round(width * (pending / (float) cap)));
			if (solid > 0) {
				graphics.fill(x, y, x + solid, y + height, 0xFF6E8F4E);
			}
			if (hatch > 0) {
				int hatchX = x + solid;
				graphics.fill(hatchX, y, hatchX + hatch, y + height, 0xFF8A6A32);
				for (int i = 0; i < hatch; i += 3) {
					graphics.fill(hatchX + i, y, hatchX + i + 1, y + height, 0xFF1A140E);
				}
			}
		}
		graphics.renderOutline(x, y, width, height, 0xFFC4A574);
	}

	public static void drawReligion(GuiGraphics graphics, String religionId, int x, int y) {
		graphics.blit(religionTexture(religionId), x, y, 0.0F, 0.0F, 16, 16, 16, 16);
	}

	public static ResourceLocation religionTexture(String religionId) {
		String id = religionId == null || religionId.isEmpty() ? "folk" : religionId;
		return NomosCity.id("textures/gui/religion_" + id + ".png");
	}

	public static int factionColor(String faction) {
		return 0xFF000000 | FactionColors.of(faction);
	}

	public static ItemStack recruitIcon(RecruitType type) {
		return new ItemStack(switch (type) {
			case ARCHER, SAMURAI_ARCHER, NOMAD, SAMURAI_ARCHER_CAVALRY, MONK_ARCHER -> Items.BOW;
			case ASHIGARU_MUSKETEER, SAMURAI_MUSKETEER, BRITISH_MUSKETEER -> Items.CROSSBOW;
			case MONK -> Items.BOOK;
			case KNIGHT, SAMURAI_CAVALRY, MONK_CAVALRY -> Items.SADDLE;
			case ARTILLERIST, SPANISH_ARTILLERIST -> Items.TNT;
			case CAPTAIN -> Items.GOLDEN_HELMET;
			case NINJA -> Items.INK_SAC;
			case SAMURAI, BRITISH, SPANISH -> Items.IRON_SWORD;
			case ASHIGARU -> Items.IRON_CHESTPLATE;
		});
	}

	public static int previewScale(RecruitType type) {
		return switch (type) {
			case KNIGHT, NOMAD, SAMURAI_CAVALRY, SAMURAI_ARCHER_CAVALRY, MONK_CAVALRY, ARTILLERIST, SPANISH_ARTILLERIST -> 16;
			case CAPTAIN, NINJA -> 24;
			default -> 28;
		};
	}

	private static int lerpColor(int from, int to, float progress) {
		int fromRed = (from >> 16) & 0xFF;
		int fromGreen = (from >> 8) & 0xFF;
		int fromBlue = from & 0xFF;
		int toRed = (to >> 16) & 0xFF;
		int toGreen = (to >> 8) & 0xFF;
		int toBlue = to & 0xFF;
		int red = (int) (fromRed + (toRed - fromRed) * progress);
		int green = (int) (fromGreen + (toGreen - fromGreen) * progress);
		int blue = (int) (fromBlue + (toBlue - fromBlue) * progress);
		return 0xFF000000 | (red << 16) | (green << 8) | blue;
	}
}
