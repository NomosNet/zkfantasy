package com.zkshogun.zkship.client.cannon;

import com.zkshogun.zkship.cannon.ArtilleryMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class ArtilleryScreen extends AbstractContainerScreen<ArtilleryMenu> {
	private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/gui/container/dispenser.png");
	private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/slot");

	public ArtilleryScreen(ArtilleryMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
		this.imageHeight = 166;
		this.inventoryLabelY = 75;
	}

	@Override
	protected void init() {
		super.init();
		int x = leftPos;
		int y = topPos;
		addRenderableWidget(Button.builder(Component.literal("-"), button -> click(3))
				.bounds(x + 72, y + 44, 16, 16)
				.build());
		addRenderableWidget(Button.builder(Component.literal("+"), button -> click(4))
				.bounds(x + 90, y + 44, 16, 16)
				.build());
		addRenderableWidget(Button.builder(Component.translatable("gui.zk-ship.fire"), button -> click(2))
				.bounds(x + 8, y + 58, 46, 16)
				.build());
		if (menu.mortar()) {
			addRenderableWidget(Button.builder(Component.literal("-"), button -> click(0))
					.bounds(x + 108, y + 58, 16, 16)
					.build());
			addRenderableWidget(Button.builder(Component.literal("+"), button -> click(1))
					.bounds(x + 126, y + 58, 16, 16)
					.build());
		}
	}

	private void click(int id) {
		if (minecraft != null && minecraft.gameMode != null) {
			minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
		}
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
		graphics.blit(TEXTURE, leftPos + 61, topPos + 16, 7, 16, 54, 54);
		graphics.blitSprite(SLOT, leftPos + 43, topPos + 25, 18, 18);
		graphics.blitSprite(SLOT, leftPos + 115, topPos + 25, 18, 18);
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
		super.renderLabels(graphics, mouseX, mouseY);
		graphics.drawString(font, Component.translatable("gui.zk-ship.powder"), 44, 16, 0x404040, false);
		graphics.drawString(font, Component.translatable("gui.zk-ship.ammo"), 116, 16, 0x404040, false);
		graphics.drawString(font, Component.translatable("gui.zk-ship.power", menu.power()), 8, 48, 0x404040, false);
		graphics.drawString(font, Component.translatable("gui.zk-ship.powder_cost", menu.power()), 110, 48, 0x404040, false);
		if (menu.mortar()) {
			graphics.drawString(font, Component.translatable("gui.zk-ship.elevation", menu.elevation()), 58, 62, 0x404040, false);
		}
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		renderTooltip(graphics, mouseX, mouseY);
	}
}
