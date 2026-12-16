package com.zkshogun.nomoscity.client.screen;

import com.zkshogun.nomoscity.client.gui.GuiButton;
import com.zkshogun.nomoscity.client.gui.GuiStyle;
import com.zkshogun.nomoscity.client.gui.ZkGuiTheme;
import com.zkshogun.nomoscity.client.ProvinceWaypoint;
import com.zkshogun.nomoscity.network.ProvinceActionPayload;
import com.zkshogun.nomoscity.network.ProvinceListPayload;
import com.zkshogun.nomoscity.province.ProvinceReligion;
import com.zkshogun.nomoscity.registry.ModItems;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

public class ProvinceListScreen extends Screen {
	private static final int PANEL_WIDTH = 440;
	private static final int CARD = 48;

	private final ProvinceListPayload payload;
	private int scroll;
	private int panelLeft;
	private int panelTop;
	private int panelHeight;
	private int visibleRows;

	public ProvinceListScreen(ProvinceListPayload payload) {
		super(Component.translatable("screen.nomos-city.list"));
		this.payload = payload;
	}

	public static void open(ProvinceListPayload payload) {
		Minecraft.getInstance().setScreen(new ProvinceListScreen(payload));
	}

	@Override
	protected void init() {
		this.panelHeight = Math.min(360, this.height - 16);
		this.panelLeft = (this.width - PANEL_WIDTH) / 2;
		this.panelTop = Math.max(6, (this.height - this.panelHeight) / 2);
		this.visibleRows = Math.max(1, (this.panelHeight - 40) / CARD);
		this.scroll = Mth.clamp(this.scroll, 0, Math.max(0, this.payload.rows().size() - this.visibleRows));
		ZkGuiTheme.reloadIfChanged();
		this.addRenderableWidget(new GuiButton(this.panelLeft + PANEL_WIDTH - 78, this.panelTop + 6, 70, 18,
			Component.translatable("gui.nomos-city.refresh"), button ->
			ClientPlayNetworking.send(new ProvinceActionPayload(BlockPos.ZERO, "list", "", 0))));
		this.addRenderableWidget(new GuiButton(this.panelLeft + PANEL_WIDTH - 138, this.panelTop + 6, 56, 18, ZkGuiTheme.switchLabel(), button -> {
			ZkGuiTheme.toggle();
			button.setMessage(ZkGuiTheme.switchLabel());
		}));
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		GuiStyle.drawDim(graphics, this.width, this.height);
		GuiStyle.drawPaperPanel(graphics, this.panelLeft, this.panelTop, PANEL_WIDTH, this.panelHeight);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawString(this.font, this.title, this.panelLeft + 8, this.panelTop + 8, GuiStyle.TITLE, false);
		int y = this.panelTop + 32;
		if (this.payload.rows().isEmpty()) {
			graphics.renderItem(new ItemStack(ModItems.PROVINCE_MARKER), this.panelLeft + 8, y);
			graphics.drawString(this.font, Component.translatable("gui.nomos-city.empty"), this.panelLeft + 30, y + 4, GuiStyle.INK_MUTED, false);
			return;
		}
		int end = Math.min(this.payload.rows().size(), this.scroll + this.visibleRows);
		for (int i = this.scroll; i < end; i++) {
			ProvinceListPayload.Row row = this.payload.rows().get(i);
			int cardY = y + (i - this.scroll) * CARD;
			boolean selected = ProvinceWaypoint.selected(new BlockPos(row.x(), row.y(), row.z()), row.dimension());
			graphics.fill(this.panelLeft + 8, cardY, this.panelLeft + PANEL_WIDTH - 8, cardY + CARD - 6, selected ? GuiStyle.ROW_SELECTED : GuiStyle.ROW);
			graphics.renderOutline(this.panelLeft + 8, cardY, PANEL_WIDTH - 16, CARD - 6, selected ? GuiStyle.FRAME_GOLD_HI : GuiStyle.FRAME_SAKURA);
			ProvinceWidgets.drawReligion(graphics, row.religion(), this.panelLeft + 14, cardY + 6);
			Component name = row.name().isEmpty() ? Component.translatable("gui.nomos-city.unclaimed") : Component.literal(row.name());
			graphics.drawString(this.font, name, this.panelLeft + 36, cardY + 6, GuiStyle.TITLE, false);
			String faction = row.faction().isEmpty() ? "—" : row.faction();
			graphics.fill(this.panelLeft + 36, cardY + 18, this.panelLeft + 72, cardY + 22, ProvinceWidgets.factionColor(row.faction()));
			graphics.drawString(this.font, faction, this.panelLeft + 78, cardY + 16, GuiStyle.INK, false);
			graphics.drawString(
				this.font,
				Component.translatable(ProvinceReligion.byId(row.religion()).translationKey()),
				this.panelLeft + 200,
				cardY + 6,
				GuiStyle.INK_MUTED,
				false
			);
			graphics.drawString(this.font, Component.translatable("level.nomos-city." + Mth.clamp(row.level(), 0, 5)), this.panelLeft + 300, cardY + 6, GuiStyle.INK, false);
			ProvinceWidgets.drawGarrison(graphics, this.panelLeft + 36, cardY + 28, 160, 6, row.cap(), row.garrison(), row.pending());
			graphics.drawString(this.font, row.garrison() + "/" + row.cap(), this.panelLeft + 202, cardY + 26, GuiStyle.INK_MUTED, false);
			graphics.drawString(this.font, row.x() + " " + row.y() + " " + row.z(), this.panelLeft + 280, cardY + 26, GuiStyle.INK_DISABLED, false);
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (button == 0 && !this.payload.rows().isEmpty()) {
			int index = cardIndex(mouseX, mouseY);
			if (index >= 0) {
				ProvinceListPayload.Row row = this.payload.rows().get(index);
				String name = row.name().isEmpty() ? "" : row.name();
				ProvinceWaypoint.toggle(new BlockPos(row.x(), row.y(), row.z()), row.dimension(), name);
				return true;
			}
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	private int cardIndex(double mouseX, double mouseY) {
		int top = this.panelTop + 32;
		if (mouseX < this.panelLeft + 8 || mouseX > this.panelLeft + PANEL_WIDTH - 8 || mouseY < top) {
			return -1;
		}
		int local = (int) mouseY - top;
		int slot = local / CARD;
		if (slot < 0 || slot >= this.visibleRows || local % CARD >= CARD - 6) {
			return -1;
		}
		int index = this.scroll + slot;
		if (index < 0 || index >= this.payload.rows().size()) {
			return -1;
		}
		return index;
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		int max = Math.max(0, this.payload.rows().size() - this.visibleRows);
		this.scroll = Mth.clamp(this.scroll - (int) Math.signum(scrollY), 0, max);
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
