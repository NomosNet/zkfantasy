package com.zkshogun.nomoscity.client.screen;

import com.zkshogun.nomoscity.client.gui.GuiButton;
import com.zkshogun.nomoscity.client.gui.GuiEditBox;
import com.zkshogun.nomoscity.client.gui.GuiStyle;
import com.zkshogun.nomoscity.client.gui.ZkGuiTheme;
import com.zkshogun.nomoscity.network.ProvinceActionPayload;
import com.zkshogun.nomoscity.network.ProvinceScreenPayload;
import com.zkshogun.nomoscity.province.Coins;
import com.zkshogun.nomoscity.province.Payments;
import com.zkshogun.nomoscity.province.Province;
import com.zkshogun.nomoscity.province.ProvinceReligion;
import com.zkshogun.nomoscity.province.RecruitType;
import com.zkshogun.nomoscity.province.ResourceOffer;
import com.zkshogun.nomoscity.province.SupplyOffer;
import com.zkshogun.nomoscity.province.WorkerRecruit;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ProvinceScreen extends Screen {
	private static final int PANEL_WIDTH = 440;
	private static final int HEADER_BOTTOM = 82;
	private static final int GAP = 8;
	private static final int SATIETY_ROW = 22;
	private static final int GRANARY_PANEL_WIDTH = 196;
	private static final int CARD = 22;
	private static final int VISIBLE_TYPES = 8;
	private static final int ORDER_HEIGHT = 36;

	private ProvinceScreenPayload payload;
	private int page;
	private int typeIndex;
	private int count = 1;
	private int typeScroll;
	private int orderScroll;
	private int previewH = 96;
	private int granaryOriginX;
	private int granaryOriginY;
	private int granaryTitleY;
	private int granarySatietyY;
	private int playerOriginX;
	private int playerOriginY;
	private int hotbarOriginY;
	private String keptName = "";
	private long receivedAt;
	private EditBoxHolder nameBox;
	private int panelLeft;
	private int panelTop;
	private int panelHeight;
	private int controlsY;
	private int hireY;
	private int granaryY;
	private int orderY;
	private int orderViewport;
	private int stripX;
	private int previewX;
	private int previewY;
	private Button stripLeft;
	private Button stripRight;
	private Button countMinus;
	private Button countPlus;
	private Button hireButton;
	private int workerIndex;
	private int workerCount = 1;
	private int supplyIndex;
	private int supplyCount = 1;
	private int workerOrderScroll;
	private int workerHireY;
	private int workerOrderY;
	private int shopY;
	private Button workerMinus;
	private Button workerPlus;
	private Button workerHire;
	private Button supplyMinus;
	private Button supplyPlus;
	private Button supplyBuy;
	private int marketIndex;
	private int marketCount = 1;
	private int marketGridY;
	private int marketControlsY;
	private Button marketMinus;
	private Button marketPlus;
	private Button marketBuy;
	private final List<Button> rushEmeralds = new ArrayList<>();
	private final List<Button> rushFoods = new ArrayList<>();
	private final Map<String, LivingEntity> previews = new HashMap<>();
	private final Set<String> previewFailed = new HashSet<>();
	private Component hoverTip;
	private ItemStack hoverStack = ItemStack.EMPTY;

	public ProvinceScreen(ProvinceScreenPayload payload) {
		super(Component.translatable("screen.nomos-city.province"));
		this.payload = payload;
		this.receivedAt = System.currentTimeMillis();
	}

	public static void open(ProvinceScreenPayload payload) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.screen instanceof ProvinceScreen screen && screen.payload.pos().equals(payload.pos())) {
			screen.apply(payload);
			return;
		}
		minecraft.setScreen(new ProvinceScreen(payload));
	}

	private void apply(ProvinceScreenPayload payload) {
		if (this.nameBox != null) {
			this.keptName = this.nameBox.box().getValue();
		}
		this.payload = payload;
		this.receivedAt = System.currentTimeMillis();
		this.rebuild();
	}

	@Override
	protected void init() {
		this.rebuild();
	}

	private void rebuild() {
		if (this.nameBox != null) {
			this.keptName = this.nameBox.box().getValue();
		}
		this.layout();
		this.clampSelection();
		this.clearWidgets();
		this.stripLeft = null;
		this.stripRight = null;
		this.countMinus = null;
		this.countPlus = null;
		this.hireButton = null;
		this.workerMinus = null;
		this.workerPlus = null;
		this.workerHire = null;
		this.supplyMinus = null;
		this.supplyPlus = null;
		this.supplyBuy = null;
		this.marketMinus = null;
		this.marketPlus = null;
		this.marketBuy = null;
		this.nameBox = null;
		this.rushEmeralds.clear();
		this.rushFoods.clear();
		this.addWidgets();
	}

	private void layout() {
		if (this.page == 1) {
			this.layoutGranary();
			return;
		}
		if (this.page == 2) {
			this.layoutWorkers();
			return;
		}
		if (this.page == 3) {
			this.layoutMarket();
			return;
		}
		this.previewH = 96;
		this.orderViewport = this.height < 430 ? 2 : 3;
		this.measureMain();
		int limit = this.height - 8;
		while (this.panelHeight > limit && this.orderViewport > 0) {
			this.orderViewport--;
			this.measureMain();
		}
		while (this.panelHeight > limit && this.previewH > 72) {
			int previousPreview = this.previewH;
			int previousHeight = this.panelHeight;
			this.previewH = Math.max(72, this.previewH - 8);
			this.measureMain();
			if (this.panelHeight >= previousHeight) {
				this.previewH = previousPreview;
				this.measureMain();
				break;
			}
		}
		this.panelLeft = (this.width - PANEL_WIDTH) / 2;
		if (this.panelHeight >= limit) {
			this.panelTop = 4;
		} else {
			this.panelTop = Math.max(4, (this.height - this.panelHeight) / 2);
		}
		if (this.panelTop + this.panelHeight > limit) {
			this.panelTop = Math.max(4, limit - this.panelHeight);
		}
		this.previewX = this.panelLeft + 8;
		this.previewY = this.panelTop + this.hireY;
		this.stripX = this.previewX + 84;
	}

	private void measureMain() {
		int cursor = HEADER_BOTTOM + GAP;
		this.controlsY = cursor;
		if (this.payload.canRegister()) {
			cursor += 24;
		}
		if (this.payload.canRequestLevel()) {
			cursor += 24;
		}
		if (this.payload.canRequestReligion()) {
			cursor += 24;
		}
		if (this.payload.canReligion()) {
			cursor += 24;
		}
		if (this.payload.canAdmin()) {
			cursor += 24;
		}
		if (this.payload.canCapture()) {
			cursor += 24;
		}
		if (this.payload.canRegister() || this.payload.canRequestLevel() || this.payload.canRequestReligion()
			|| this.payload.canReligion() || this.payload.canAdmin() || this.payload.canCapture()) {
			cursor += GAP;
		}
		this.hireY = cursor;
		cursor += this.hireBlock();
		this.granaryY = cursor;
		cursor += SATIETY_ROW;
		int orders = this.payload.orders().size();
		int shown = orders == 0 ? 0 : Math.min(this.orderViewport, orders);
		this.orderY = cursor;
		if (shown > 0) {
			cursor += shown * ORDER_HEIGHT + GAP;
		}
		this.panelHeight = cursor + 6;
	}

	private int hireBlock() {
		if (this.payload.canHire() && this.payload.nomosikiLoaded()) {
			return Math.max(this.previewH, this.costOffset() + 24);
		}
		if (!this.payload.nomosikiLoaded()) {
			return 22;
		}
		return 0;
	}

	private int cardsOffset() {
		return this.previewH < 96 ? 22 : 28;
	}

	private int controlsOffset() {
		return this.previewH < 96 ? 46 : 56;
	}

	private int costOffset() {
		return this.previewH < 96 ? 74 : 84;
	}

	private void layoutGranary() {
		int slot = GuiStyle.SLOT_SIZE;
		int y = 30;
		this.granaryTitleY = y;
		y += 16;
		this.granarySatietyY = y;
		y += 16;
		this.granaryOriginY = y;
		y += slot + 10;
		y += 14;
		this.playerOriginY = y;
		y += slot * 3 + 4;
		this.hotbarOriginY = y;
		y += slot + 8;
		this.panelHeight = y;
		this.panelLeft = (this.width - GRANARY_PANEL_WIDTH) / 2;
		int limit = this.height - 8;
		if (this.panelHeight >= limit) {
			this.panelTop = 4;
		} else {
			this.panelTop = Math.max(4, (this.height - this.panelHeight) / 2);
		}
		if (this.panelTop + this.panelHeight > limit) {
			this.panelTop = Math.max(4, limit - this.panelHeight);
		}
		int slotsX = this.panelLeft + (GRANARY_PANEL_WIDTH - Province.GRANARY_SLOTS * slot) / 2;
		this.granaryOriginX = slotsX;
		this.playerOriginX = slotsX;
		this.granaryTitleY += this.panelTop;
		this.granarySatietyY += this.panelTop;
		this.granaryOriginY += this.panelTop;
		this.playerOriginY += this.panelTop;
		this.hotbarOriginY += this.panelTop;
	}

	private void clampSelection() {
		if (this.page == 2) {
			this.clampWorkers();
			return;
		}
		if (this.page == 3) {
			this.clampMarket();
			return;
		}
		RecruitType[] types = RecruitType.values();
		this.typeIndex = Mth.clamp(this.typeIndex, 0, types.length - 1);
		ProvinceReligion religion = ProvinceReligion.byId(this.payload.religion());
		if (!types[this.typeIndex].unlockedAt(this.payload.level(), religion)) {
			for (int i = 0; i < types.length; i++) {
				if (types[i].unlockedAt(this.payload.level(), religion)) {
					this.typeIndex = i;
					break;
				}
			}
		}
		int slots = freeSlots();
		int max = Math.max(1, Math.min(64, slots));
		this.count = Mth.clamp(this.count, 1, max);
		this.typeScroll = Mth.clamp(this.typeScroll, 0, maxTypeScroll());
		if (this.typeIndex < this.typeScroll) {
			this.typeScroll = this.typeIndex;
		} else if (this.typeIndex >= this.typeScroll + VISIBLE_TYPES) {
			this.typeScroll = this.typeIndex - VISIBLE_TYPES + 1;
		}
		this.orderScroll = Mth.clamp(this.orderScroll, 0, maxOrderScroll());
	}

	private void addWidgets() {
		ZkGuiTheme.reloadIfChanged();
		if (this.page == 1) {
			this.addGranaryWidgets();
			return;
		}
		if (this.page == 2) {
			this.addWorkerWidgets();
			return;
		}
		if (this.page == 3) {
			this.addMarketWidgets();
			return;
		}
		int x = this.panelLeft + 8;
		int y = this.panelTop + this.controlsY;
		if (this.payload.canRegister()) {
			GuiEditBox box = new GuiEditBox(this.font, x, y, 250, 18, Component.translatable("gui.nomos-city.name"));
			box.setMaxLength(32);
			box.setValue(this.keptName);
			this.addRenderableWidget(box);
			this.nameBox = new EditBoxHolder(box);
			this.addRenderableWidget(new GuiButton(x + 256, y - 1, 160, 20, Component.translatable("gui.nomos-city.register"), button ->
				send("register", box.getValue(), 0)));
			y += 24;
		}
		if (this.payload.canRequestLevel()) {
			Component label = this.payload.levelRequestPending()
				? Component.translatable("gui.nomos-city.request_sent")
				: Component.translatable("gui.nomos-city.request_level");
			GuiButton levelRequest = new GuiButton(x, y, 250, 20, label, button -> send("request_level", "", 0));
			levelRequest.active = !this.payload.levelRequestPending();
			this.addRenderableWidget(levelRequest);
			y += 24;
		}
		if (this.payload.canRequestReligion()) {
			if (this.payload.religionRequestPending()) {
				GuiButton sent = new GuiButton(x, y, 250, 20, Component.translatable("gui.nomos-city.request_sent"), button -> {
				});
				sent.active = false;
				this.addRenderableWidget(sent);
			} else {
				int gap = 4;
				int width = (PANEL_WIDTH - 16 - gap * 3) / 4;
				int buttonX = x;
				for (ProvinceReligion religion : ProvinceReligion.values()) {
					GuiButton choice = new GuiButton(buttonX, y, width, 20, Component.translatable(religion.translationKey()), button ->
						send("request_religion", religion.id(), 0));
					choice.active = !religion.id().equals(this.payload.religion());
					this.addRenderableWidget(choice);
					buttonX += width + gap;
				}
			}
			y += 24;
		}
		if (this.payload.canReligion()) {
			this.addRenderableWidget(new GuiButton(x, y, 250, 20, Component.translatable("gui.nomos-city.religion", religionName()), button ->
				send("religion", "", 0)));
			y += 24;
		}
		if (this.payload.canAdmin()) {
			this.addRenderableWidget(new GuiButton(x, y, 90, 20, Component.translatable("gui.nomos-city.level_down"), button -> send("level", "", -1)));
			this.addRenderableWidget(new GuiButton(x + 94, y, 90, 20, Component.translatable("gui.nomos-city.level_up"), button -> send("level", "", 1)));
			this.addRenderableWidget(new GuiButton(x + 192, y, 110, 20, Component.translatable("gui.nomos-city.radius_down"), button -> send("radius", "", -16)));
			this.addRenderableWidget(new GuiButton(x + 306, y, 110, 20, Component.translatable("gui.nomos-city.radius_up"), button -> send("radius", "", 16)));
			y += 24;
		}
		if (this.payload.canCapture()) {
			Component label = this.payload.captureSecondsLeft() > 0
				? Component.translatable("gui.nomos-city.capturing", this.payload.captureSecondsLeft())
				: Component.translatable("gui.nomos-city.capture");
			this.addRenderableWidget(new GuiButton(x, y, 250, 20, label, button -> send("capture", "", 0)));
		}
		if (this.payload.canHire() && this.payload.nomosikiLoaded()) {
			int stripY = this.panelTop + this.hireY + this.cardsOffset();
			this.stripLeft = this.addRenderableWidget(new GuiButton(this.stripX, stripY, 16, 20, Component.literal("<"), button ->
				this.typeScroll = Math.max(0, this.typeScroll - 1)));
			this.stripRight = this.addRenderableWidget(new GuiButton(this.stripX + 18 + VISIBLE_TYPES * (CARD + 2), stripY, 16, 20, Component.literal(">"), button ->
				this.typeScroll = Math.min(maxTypeScroll(), this.typeScroll + 1)));
			int controls = this.panelTop + this.hireY + this.controlsOffset();
			this.countMinus = this.addRenderableWidget(new GuiButton(this.stripX, controls, 20, 20, Component.literal("-"), button ->
				this.count = Math.max(1, this.count - 1)));
			this.countPlus = this.addRenderableWidget(new GuiButton(this.stripX + 48, controls, 20, 20, Component.literal("+"), button -> {
				int slots = Math.max(1, Math.min(64, freeSlots()));
				this.count = Math.min(slots, this.count + 1);
			}));
			this.hireButton = this.addRenderableWidget(new GuiButton(this.stripX + 76, controls, 90, 20, Component.translatable("gui.nomos-city.hire"), button -> {
				RecruitType type = selected();
				if (type != null) {
					send("hire", type.id(), this.count);
				}
			}));
		}
		int shown = Math.min(this.orderViewport, Math.max(0, this.payload.orders().size() - this.orderScroll));
		for (int i = 0; i < shown && this.payload.canHire(); i++) {
			ProvinceScreenPayload.OrderView order = this.payload.orders().get(this.orderScroll + i);
			int row = this.panelTop + this.orderY + i * ORDER_HEIGHT + 8;
			int buttonX = this.panelLeft + PANEL_WIDTH - 50;
			Button emerald = new GuiButton(buttonX, row, 18, 18, Component.empty(), button -> send("rush_emerald", order.id(), 0))
				.withTooltip(Tooltip.create(Component.translatable("gui.nomos-city.rush_emerald_tip", this.payload.secondsPerValue())));
			Button food = new GuiButton(buttonX + 22, row, 18, 18, Component.empty(), button -> send("rush_food", order.id(), 0))
				.withTooltip(Tooltip.create(Component.translatable(
					"gui.nomos-city.rush_food_tip",
					this.payload.secondsPerValue(),
					trimNumber(this.payload.rushChunkTimes10() / 10.0F)
				)));
			this.rushEmeralds.add(this.addRenderableWidget(emerald));
			this.rushFoods.add(this.addRenderableWidget(food));
		}
		this.addRenderableWidget(new GuiButton(this.panelLeft + PANEL_WIDTH - 78, this.panelTop + 6, 70, 18,
			Component.translatable("gui.nomos-city.refresh"), button -> send("refresh", "", 0)));
		this.addRenderableWidget(themeButton(this.panelLeft + PANEL_WIDTH - 138, this.panelTop + 6));
		if (this.payload.canHire()) {
			int shopX = this.payload.workersLoaded() ? PANEL_WIDTH - 234 : PANEL_WIDTH - 156;
			this.addRenderableWidget(new GuiButton(this.panelLeft + shopX, this.panelTop + this.granaryY, 70, 18,
				Component.translatable("gui.nomos-city.market"), button -> {
					this.page = 3;
					this.rebuild();
				}));
			if (this.payload.workersLoaded()) {
				this.addRenderableWidget(new GuiButton(this.panelLeft + PANEL_WIDTH - 156, this.panelTop + this.granaryY, 70, 18,
					Component.translatable("gui.nomos-city.workers_page"), button -> {
						this.page = 2;
						this.rebuild();
					}));
			}
			this.addRenderableWidget(new GuiButton(this.panelLeft + PANEL_WIDTH - 78, this.panelTop + this.granaryY, 70, 18,
				Component.translatable("gui.nomos-city.granary"), button -> {
					this.page = 1;
					this.rebuild();
				}));
		}
	}

	private void addGranaryWidgets() {
		int top = this.panelTop + 6;
		this.addRenderableWidget(new GuiButton(this.panelLeft + GRANARY_PANEL_WIDTH - 124, top, 56, 18,
			Component.translatable("gui.nomos-city.back"), button -> {
				this.page = 0;
				this.rebuild();
			}));
		this.addRenderableWidget(themeButton(this.panelLeft + GRANARY_PANEL_WIDTH - 64, top));
	}

	private GuiButton themeButton(int x, int y) {
		return new GuiButton(x, y, 56, 18, ZkGuiTheme.switchLabel(), button -> {
			ZkGuiTheme.toggle();
			button.setMessage(ZkGuiTheme.switchLabel());
		});
	}

	private void send(String action, String arg, int amount) {
		ClientPlayNetworking.send(new ProvinceActionPayload(this.payload.pos(), action, arg == null ? "" : arg, amount));
	}

	@Override
	public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		GuiStyle.drawDim(graphics, this.width, this.height);
		int panelWidth = this.page == 1 ? GRANARY_PANEL_WIDTH : PANEL_WIDTH;
		GuiStyle.drawPaperPanel(graphics, this.panelLeft, this.panelTop, panelWidth, this.panelHeight);
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		this.hoverTip = null;
		this.hoverStack = ItemStack.EMPTY;
		if (this.page == 1) {
			super.render(graphics, mouseX, mouseY, partialTick);
			this.renderGranaryPage(graphics, mouseX, mouseY);
			this.renderCursor(graphics, mouseX, mouseY);
			return;
		}
		if (this.page == 2) {
			this.updateWorkerButtons();
			updateRushButtons(this.payload.workerOrders(), this.workerOrderScroll);
			super.render(graphics, mouseX, mouseY, partialTick);
			this.renderWorkers(graphics, mouseX, mouseY);
			this.renderCursor(graphics, mouseX, mouseY);
			return;
		}
		if (this.page == 3) {
			this.updateMarketButtons();
			super.render(graphics, mouseX, mouseY, partialTick);
			this.renderMarket(graphics, mouseX, mouseY);
			this.renderCursor(graphics, mouseX, mouseY);
			return;
		}
		if (this.stripLeft != null) {
			this.stripLeft.active = this.typeScroll > 0;
		}
		if (this.stripRight != null) {
			this.stripRight.active = this.typeScroll < maxTypeScroll();
		}
		if (this.countMinus != null) {
			this.countMinus.active = this.count > 1;
		}
		if (this.countPlus != null) {
			this.countPlus.active = this.count < Math.max(1, Math.min(64, freeSlots()));
		}
		if (this.hireButton != null) {
			RecruitType type = selected();
			this.hireButton.active = type != null && this.unlocked(type) && freeSlots() > 0;
		}
		updateRushButtons(this.payload.orders(), this.orderScroll);
		super.render(graphics, mouseX, mouseY, partialTick);
		renderHeader(graphics, mouseX, mouseY);
		renderHire(graphics, mouseX, mouseY);
		renderSatiety(graphics);
		renderOrders(graphics, mouseX, mouseY);
		this.renderCursor(graphics, mouseX, mouseY);
	}

	private void renderCursor(GuiGraphics graphics, int mouseX, int mouseY) {
		ItemStack carried = this.minecraft.player == null ? ItemStack.EMPTY : this.minecraft.player.containerMenu.getCarried();
		if (!carried.isEmpty()) {
			graphics.renderItem(carried, mouseX - 8, mouseY - 8);
			graphics.renderItemDecorations(this.font, carried, mouseX - 8, mouseY - 8);
		}
		if (!this.hoverStack.isEmpty()) {
			graphics.renderTooltip(this.font, this.hoverStack, mouseX, mouseY);
		} else if (this.hoverTip != null) {
			graphics.renderTooltip(this.font, this.hoverTip, mouseX, mouseY);
		}
	}

	private void renderHeader(GuiGraphics graphics, int mouseX, int mouseY) {
		int x = this.panelLeft + 8;
		int y = this.panelTop + 8;
		Component title = this.payload.name().isEmpty()
			? Component.translatable("gui.nomos-city.unclaimed")
			: Component.literal(this.payload.name());
		graphics.drawString(this.font, title, x, y, GuiStyle.TITLE, false);
		y += 14;
		String faction = this.payload.faction().isEmpty() ? "—" : this.payload.faction();
		graphics.fill(x, y + 2, x + 48, y + 6, ProvinceWidgets.factionColor(this.payload.faction()));
		graphics.drawString(this.font, Component.translatable("gui.nomos-city.faction", faction), x + 54, y, GuiStyle.INK, false);
		y += 14;
		ProvinceWidgets.drawReligion(graphics, this.payload.religion(), x, y - 4);
		graphics.drawString(this.font, religionName(), x + 20, y, GuiStyle.INK, false);
		graphics.drawString(this.font, Component.translatable(levelKey()), x + 160, y, GuiStyle.TITLE, false);
		y += 16;
		ProvinceWidgets.drawGarrison(graphics, x, y, 180, 8, this.payload.cap(), this.payload.pending(), 0);
		graphics.drawString(this.font, Component.translatable("gui.nomos-city.garrison", this.payload.pending(), this.payload.cap()), x + 186, y, GuiStyle.INK, false);
		y += 14;
		drawBadge(graphics, mouseX, mouseY, x, y, new ItemStack(Items.IRON_PICKAXE), this.payload.miners(), "gui.nomos-city.badge_miners");
		drawBadge(graphics, mouseX, mouseY, x + 36, y, new ItemStack(Items.IRON_HOE), this.payload.farmers(), "gui.nomos-city.badge_farmers");
		drawBadge(graphics, mouseX, mouseY, x + 72, y, new ItemStack(Items.IRON_AXE), this.payload.lumberjacks(), "gui.nomos-city.badge_lumberjacks");
		drawBadge(graphics, mouseX, mouseY, x + 108, y, new ItemStack(Items.BUNDLE), this.payload.couriers(), "gui.nomos-city.badge_couriers");
		drawBadge(graphics, mouseX, mouseY, x + 144, y, new ItemStack(Items.LEAD), this.payload.breeders(), "gui.nomos-city.badge_breeders");
		drawBadge(graphics, mouseX, mouseY, x + 180, y, new ItemStack(Items.OAK_BOAT), this.payload.ships(), "gui.nomos-city.badge_ships");
		drawBadge(graphics, mouseX, mouseY, x, y + 18, new ItemStack(Items.FISHING_ROD), this.payload.fishers(), "gui.nomos-city.badge_fishers");
		graphics.drawString(this.font, Component.translatable("gui.nomos-city.radius", this.payload.radius()), x + 230, y + 4, GuiStyle.INK_MUTED, false);
	}

	private void drawBadge(GuiGraphics graphics, int mouseX, int mouseY, int x, int y, ItemStack icon, int amount, String key) {
		graphics.renderItem(icon, x, y);
		graphics.drawString(this.font, Integer.toString(amount), x + 16, y + 4, GuiStyle.INK, true);
		if (mouseX >= x && mouseX < x + 32 && mouseY >= y && mouseY < y + 16) {
			this.hoverTip = Component.translatable(key, amount);
		}
	}

	private void renderHire(GuiGraphics graphics, int mouseX, int mouseY) {
		int x = this.panelLeft + 8;
		if (!this.payload.nomosikiLoaded()) {
			graphics.drawString(this.font, Component.translatable("gui.nomos-city.need_nomosiki"), x, this.panelTop + this.hireY + 6, 0xFFE0A0A0, false);
			return;
		}
		if (!this.payload.canHire()) {
			return;
		}
		if (this.payload.level() <= 0) {
			graphics.drawString(this.font, Component.translatable("message.nomos-city.level_unset"), this.stripX, this.panelTop + this.hireY + 6, 0xFFE0A0A0, false);
		}
		RecruitType type = selected();
		if (type == null) {
			return;
		}
		graphics.renderOutline(this.previewX, this.previewY, 72, this.previewH, GuiStyle.FRAME_GOLD);
		LivingEntity entity = preview(type);
		if (entity != null && !this.previewFailed.contains(type.entityId())) {
			RenderSystem.disableDepthTest();
			try {
				InventoryScreen.renderEntityInInventoryFollowsMouse(
					graphics,
					this.previewX + 1,
					this.previewY + 1,
					this.previewX + 71,
					this.previewY + this.previewH - 1,
					ProvinceWidgets.previewScale(type),
					0.0625F,
					mouseX,
					mouseY,
					entity
				);
			} catch (RuntimeException exception) {
				this.previewFailed.add(type.entityId());
				entity = null;
			} finally {
				RenderSystem.enableDepthTest();
			}
		}
		if (entity == null || this.previewFailed.contains(type.entityId())) {
			graphics.renderItem(ProvinceWidgets.recruitIcon(type), this.previewX + 28, this.previewY + 40);
		}
		int textX = this.stripX;
		int textY = this.panelTop + this.hireY + 4;
		graphics.drawString(this.font, Component.translatable(type.translationKey()), textX, textY, GuiStyle.TITLE, false);
		for (int i = 0; i < type.value(); i++) {
			graphics.fill(textX + i * 6, textY + 12, textX + i * 6 + 4, textY + 16, GuiStyle.ACCENT);
		}
		int cardY = this.panelTop + this.hireY + this.cardsOffset();
		int cardsX = this.stripX + 18;
		RecruitType[] types = RecruitType.values();
		for (int i = 0; i < VISIBLE_TYPES; i++) {
			int index = this.typeScroll + i;
			if (index >= types.length) {
				break;
			}
			RecruitType cardType = types[index];
			boolean levelLocked = this.levelLocked(cardType);
			boolean religionLocked = this.religionLocked(cardType);
			boolean locked = levelLocked || religionLocked;
			boolean selected = index == this.typeIndex;
			int cx = cardsX + i * (CARD + 2);
			graphics.fill(cx, cardY, cx + CARD, cardY + CARD, locked ? GuiStyle.BUTTON_DISABLED : GuiStyle.BUTTON);
			graphics.renderOutline(cx, cardY, CARD, CARD, selected ? GuiStyle.FRAME_GOLD_HI : GuiStyle.FRAME_SAKURA);
			graphics.renderItem(ProvinceWidgets.recruitIcon(cardType), cx + 3, cardY + 3);
			if (locked) {
				graphics.fill(cx, cardY, cx + CARD, cardY + CARD, 0x99000000);
				if (levelLocked) {
					graphics.drawString(this.font, Integer.toString(cardType.minLevel()), cx + 12, cardY + 12, GuiStyle.FRAME_GOLD_HI, true);
				}
			}
			if (mouseX >= cx && mouseX < cx + CARD && mouseY >= cardY && mouseY < cardY + CARD) {
				this.hoverTip = this.lockTip(cardType, levelLocked, religionLocked);
			}
		}
		graphics.drawString(this.font, Component.translatable("gui.nomos-city.count", this.count), this.stripX + 24, this.panelTop + this.hireY + this.controlsOffset() + 6, GuiStyle.TITLE, false);
		int costY = this.panelTop + this.hireY + this.costOffset();
		int coins = type.coinCost() * this.count;
		float food = type.value() * this.count * (this.payload.saturationTimes10() / 10.0F);
		int seconds = type.value() * this.count * this.payload.secondsPerValue();
		boolean coinsOk = this.minecraft.player != null && Payments.countCopper(this.minecraft.player.getInventory()) >= coins;
		float haveFood = this.payload.granarySaturationTimes10() / 10.0F;
		if (this.minecraft.player != null) {
			haveFood += Payments.availableFood(this.minecraft.player.getInventory(), this.payload.minFoodTimes10() / 10.0F);
		}
		boolean foodOk = haveFood + 0.001F >= food;
		int cursor = textX;
		int coinColor = coinsOk ? GuiStyle.INK : 0xFFE07070;
		for (Coins.Part part : Coins.parts(coins)) {
			graphics.renderItem(new ItemStack(part.item()), cursor, costY - 4);
			String amount = Integer.toString(part.count());
			graphics.drawString(this.font, amount, cursor + 18, costY, coinColor, false);
			cursor += 22 + this.font.width(amount);
		}
		cursor += 6;
		graphics.renderItem(new ItemStack(Items.BREAD), cursor, costY - 4);
		graphics.drawString(this.font, Integer.toString(Math.round(food)), cursor + 18, costY, foodOk ? GuiStyle.INK : 0xFFE07070, false);
		graphics.drawString(this.font, ProvinceWidgets.formatTime(seconds), cursor + 48, costY, GuiStyle.INK, false);
	}

	private void renderSatiety(GuiGraphics graphics) {
		int x = this.panelLeft + 8;
		int y = this.panelTop + this.granaryY + 5;
		float need = this.satietyNeed();
		float have = this.payload.granarySaturationTimes10() / 10.0F;
		Component label = Component.translatable("gui.nomos-city.satiety_bar", trimNumber(have), trimNumber(Math.max(need, have)));
		int textW = this.font.width(label);
		int reserve = !this.payload.canHire() ? 8 : (this.payload.workersLoaded() ? 242 : 164);
		int barX = x + textW + 8;
		int barW = Math.max(40, this.panelLeft + PANEL_WIDTH - reserve - barX);
		graphics.drawString(this.font, label, x, y, GuiStyle.INK_MUTED, false);
		float progress = need <= 0.01F ? (have > 0.0F ? 1.0F : 0.0F) : Math.min(1.0F, have / need);
		ProvinceWidgets.drawProgress(graphics, barX, y, barW, 8, progress);
	}

	private float satietyNeed() {
		RecruitType type = selected();
		if (type == null || !this.payload.canHire()) {
			return 0.0F;
		}
		return type.value() * this.count * (this.payload.saturationTimes10() / 10.0F);
	}

	private void renderGranaryPage(GuiGraphics graphics, int mouseX, int mouseY) {
		graphics.drawString(this.font, Component.translatable("gui.nomos-city.granary"), this.panelLeft + 8, this.granaryTitleY, GuiStyle.TITLE, false);
		if (mouseX >= this.panelLeft + 8 && mouseX < this.panelLeft + 70 && mouseY >= this.granaryTitleY && mouseY < this.granaryTitleY + 12) {
			this.hoverTip = Component.translatable("gui.nomos-city.granary_hint");
		}
		float need = this.satietyNeed();
		float have = this.payload.granarySaturationTimes10() / 10.0F;
		Component label = Component.translatable("gui.nomos-city.satiety_bar", trimNumber(have), trimNumber(Math.max(need, have)));
		graphics.drawString(this.font, label, this.panelLeft + 8, this.granarySatietyY, GuiStyle.INK_MUTED, false);
		int barX = this.panelLeft + 8 + this.font.width(label) + 6;
		int barW = this.panelLeft + GRANARY_PANEL_WIDTH - 8 - barX;
		float progress = need <= 0.01F ? (have > 0.0F ? 1.0F : 0.0F) : Math.min(1.0F, have / need);
		if (barW >= 16) {
			ProvinceWidgets.drawProgress(graphics, barX, this.granarySatietyY, barW, 8, progress);
		}
		for (int i = 0; i < Province.GRANARY_SLOTS; i++) {
			ItemStack stack = i < this.payload.granary().size() ? this.payload.granary().get(i) : ItemStack.EMPTY;
			this.drawStoredSlot(graphics, mouseX, mouseY, this.granaryOriginX + i * GuiStyle.SLOT_SIZE, this.granaryOriginY, stack);
		}
		graphics.drawString(this.font, Component.translatable("gui.nomos-city.inventory"), this.playerOriginX, this.playerOriginY - 12, GuiStyle.TITLE, false);
		if (this.minecraft.player == null) {
			return;
		}
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				ItemStack stack = this.minecraft.player.getInventory().getItem(9 + row * 9 + col);
				this.drawStoredSlot(graphics, mouseX, mouseY, this.playerOriginX + col * GuiStyle.SLOT_SIZE, this.playerOriginY + row * GuiStyle.SLOT_SIZE, stack);
			}
		}
		for (int col = 0; col < 9; col++) {
			ItemStack stack = this.minecraft.player.getInventory().getItem(col);
			this.drawStoredSlot(graphics, mouseX, mouseY, this.playerOriginX + col * GuiStyle.SLOT_SIZE, this.hotbarOriginY, stack);
		}
	}

	private void drawStoredSlot(GuiGraphics graphics, int mouseX, int mouseY, int x, int y, ItemStack stack) {
		GuiStyle.drawSlot(graphics, x, y);
		if (stack.isEmpty()) {
			return;
		}
		graphics.renderItem(stack, x + 1, y + 1);
		graphics.renderItemDecorations(this.font, stack, x + 1, y + 1);
		if (mouseX >= x && mouseX < x + GuiStyle.SLOT_SIZE && mouseY >= y && mouseY < y + GuiStyle.SLOT_SIZE) {
			this.hoverStack = stack;
			this.hoverTip = null;
		}
	}

	private void renderOrders(GuiGraphics graphics, int mouseX, int mouseY) {
		int shown = Math.min(this.orderViewport, Math.max(0, this.payload.orders().size() - this.orderScroll));
		int x = this.panelLeft + 8;
		for (int i = 0; i < shown; i++) {
			ProvinceScreenPayload.OrderView order = this.payload.orders().get(this.orderScroll + i);
			int row = this.panelTop + this.orderY + i * ORDER_HEIGHT;
			graphics.fill(x, row, this.panelLeft + PANEL_WIDTH - 8, row + ORDER_HEIGHT - 4, GuiStyle.ROW);
			RecruitType type = RecruitType.byId(order.typeId());
			if (type != null) {
				graphics.renderItem(ProvinceWidgets.recruitIcon(type), x + 2, row + 2);
			}
			float left = Math.max(0.0F, order.secondsLeft() - (System.currentTimeMillis() - this.receivedAt) / 1000.0F);
			Component name = Component.translatable("recruit.nomos-city." + order.typeId());
			graphics.drawString(this.font, Component.translatable("gui.nomos-city.order_card", name, order.count()), x + 22, row + 4, GuiStyle.INK, false);
			String buyer = order.buyer() == null || order.buyer().isEmpty() ? "—" : order.buyer();
			graphics.drawString(this.font, Component.literal(this.font.plainSubstrByWidth(buyer, 120)), x + 180, row + 4, GuiStyle.INK_MUTED, false);
			int base = Math.max(1, order.baseSeconds());
			float progress = 1.0F - Mth.clamp(left / base, 0.0F, 1.0F);
			int barX = x + 22;
			int barW = PANEL_WIDTH - 90;
			ProvinceWidgets.drawProgress(graphics, barX, row + 16, barW, 8, progress);
			graphics.drawString(this.font, ProvinceWidgets.formatTime(left), barX + 4, row + 16, GuiStyle.TITLE, true);
			if (left <= 0.05F) {
				float pulse = 0.25F + 0.2F * (float) Math.sin(System.currentTimeMillis() / 80.0);
				int alpha = (int) (pulse * 255.0F);
				graphics.fill(x, row, this.panelLeft + PANEL_WIDTH - 8, row + ORDER_HEIGHT - 4, (alpha << 24) | (GuiStyle.ACCENT & 0xFFFFFF));
			}
		}
		for (int i = 0; i < this.rushEmeralds.size() && i < shown; i++) {
			Button emerald = this.rushEmeralds.get(i);
			Button food = this.rushFoods.get(i);
			graphics.renderItem(new ItemStack(Items.EMERALD), emerald.getX() + 1, emerald.getY() + 1);
			graphics.renderItem(new ItemStack(Items.BREAD), food.getX() + 1, food.getY() + 1);
		}
	}

	private void updateRushButtons(List<ProvinceScreenPayload.OrderView> orders, int scroll) {
		int shown = Math.min(this.rushEmeralds.size(), Math.max(0, orders.size() - scroll));
		for (int i = 0; i < this.rushEmeralds.size(); i++) {
			boolean active = false;
			if (i < shown) {
				ProvinceScreenPayload.OrderView order = orders.get(scroll + i);
				float left = Math.max(0.0F, order.secondsLeft() - (System.currentTimeMillis() - this.receivedAt) / 1000.0F);
				float floor = order.baseSeconds() * (this.payload.minDurationPercent() / 100.0F);
				active = left > floor + 0.05F;
			}
			this.rushEmeralds.get(i).active = active;
			this.rushFoods.get(i).active = active;
		}
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button) {
		if (this.page == 1) {
			if ((button == 0 || button == 1) && this.clickGranaryPage(mouseX, mouseY, button)) {
				return true;
			}
			return super.mouseClicked(mouseX, mouseY, button);
		}
		if (this.page == 2) {
			if (button == 0) {
				this.clickWorker(mouseX, mouseY);
				this.clickSupply(mouseX, mouseY);
			}
			return super.mouseClicked(mouseX, mouseY, button);
		}
		if (this.page == 3) {
			if (button == 0) {
				this.clickMarket(mouseX, mouseY);
			}
			return super.mouseClicked(mouseX, mouseY, button);
		}
		if (button == 0 && clickRecruit(mouseX, mouseY)) {
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	private boolean clickRecruit(double mouseX, double mouseY) {
		if (!this.payload.canHire() || !this.payload.nomosikiLoaded()) {
			return false;
		}
		int cardY = this.panelTop + this.hireY + this.cardsOffset();
		int cardsX = this.stripX + 18;
		if (mouseY < cardY || mouseY >= cardY + CARD) {
			return false;
		}
		int local = (int) mouseX - cardsX;
		if (local < 0) {
			return false;
		}
		int slot = local / (CARD + 2);
		if (slot < 0 || slot >= VISIBLE_TYPES || local % (CARD + 2) >= CARD) {
			return false;
		}
		int index = this.typeScroll + slot;
		if (index < 0 || index >= RecruitType.values().length) {
			return false;
		}
		this.typeIndex = index;
		return true;
	}

	private boolean clickGranaryPage(double mouseX, double mouseY, int button) {
		if (!this.payload.canHire()) {
			return false;
		}
		int granary = this.slotAt(mouseX, mouseY, this.granaryOriginX, this.granaryOriginY, Province.GRANARY_SLOTS, 1);
		if (granary >= 0) {
			this.sendGranaryClick(true, granary, button);
			return true;
		}
		int inventory = this.slotAt(mouseX, mouseY, this.playerOriginX, this.playerOriginY, 9, 3);
		if (inventory >= 0) {
			this.sendGranaryClick(false, 9 + inventory, button);
			return true;
		}
		int hotbar = this.slotAt(mouseX, mouseY, this.playerOriginX, this.hotbarOriginY, 9, 1);
		if (hotbar >= 0) {
			this.sendGranaryClick(false, hotbar, button);
			return true;
		}
		return false;
	}

	private int slotAt(double mouseX, double mouseY, int originX, int originY, int cols, int rows) {
		if (mouseX < originX || mouseY < originY) {
			return -1;
		}
		int col = (int) (mouseX - originX) / GuiStyle.SLOT_SIZE;
		int row = (int) (mouseY - originY) / GuiStyle.SLOT_SIZE;
		if (col < 0 || row < 0 || col >= cols || row >= rows) {
			return -1;
		}
		return row * cols + col;
	}

	private void sendGranaryClick(boolean granary, int slot, int button) {
		int packed = (slot & 0xFF) | ((button & 0xFF) << 8) | (hasShiftDown() ? 1 << 16 : 0);
		send("granary_click", granary ? "g" : "p", packed);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (this.page == 1 || this.page == 3) {
			return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
		}
		if (this.page == 2) {
			int direction = (int) Math.signum(scrollY);
			int ordersHeight = Math.min(this.orderViewport, this.payload.workerOrders().size()) * ORDER_HEIGHT;
			if (ordersHeight > 0 && mouseX >= this.panelLeft && mouseX < this.panelLeft + PANEL_WIDTH && mouseY >= this.panelTop + this.workerOrderY && mouseY < this.panelTop + this.workerOrderY + ordersHeight) {
				int next = Mth.clamp(this.workerOrderScroll - direction, 0, maxWorkerOrderScroll());
				if (next != this.workerOrderScroll) {
					this.workerOrderScroll = next;
					this.rebuild();
				}
				return true;
			}
			return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
		}
		int direction = (int) Math.signum(scrollY);
		int stripY = this.panelTop + this.hireY + this.cardsOffset();
		int stripW = 18 + VISIBLE_TYPES * (CARD + 2) + 16;
		if (mouseX >= this.stripX && mouseX < this.stripX + stripW && mouseY >= stripY && mouseY < stripY + CARD) {
			this.typeScroll = Mth.clamp(this.typeScroll - direction, 0, maxTypeScroll());
			return true;
		}
		int ordersHeight = Math.min(this.orderViewport, this.payload.orders().size()) * ORDER_HEIGHT;
		if (ordersHeight > 0 && mouseX >= this.panelLeft && mouseX < this.panelLeft + PANEL_WIDTH && mouseY >= this.panelTop + this.orderY && mouseY < this.panelTop + this.orderY + ordersHeight) {
			int next = Mth.clamp(this.orderScroll - direction, 0, maxOrderScroll());
			if (next != this.orderScroll) {
				this.orderScroll = next;
				this.rebuild();
			}
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private LivingEntity preview(RecruitType type) {
		if (this.previewFailed.contains(type.entityId()) || this.minecraft.level == null) {
			return null;
		}
		LivingEntity cached = this.previews.get(type.entityId());
		if (cached != null) {
			return cached;
		}
		ResourceLocation id = ResourceLocation.parse(type.entityId());
		if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
			this.previewFailed.add(type.entityId());
			return null;
		}
		try {
			EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.get(id);
			Entity created = entityType.create(this.minecraft.level);
			if (!(created instanceof LivingEntity living)) {
				this.previewFailed.add(type.entityId());
				return null;
			}
			living.setYRot(180.0F);
			living.yBodyRot = 180.0F;
			living.yHeadRot = 180.0F;
			this.previews.put(type.entityId(), living);
			return living;
		} catch (RuntimeException exception) {
			this.previewFailed.add(type.entityId());
			return null;
		}
	}

	@Override
	public void onClose() {
		if (this.page == 1 || this.page == 2 || this.page == 3) {
			this.page = 0;
			this.rebuild();
			return;
		}
		this.previews.clear();
		this.previewFailed.clear();
		super.onClose();
	}

	private boolean unlocked(RecruitType type) {
		return type.unlockedAt(this.payload.level(), ProvinceReligion.byId(this.payload.religion()));
	}

	private boolean levelLocked(RecruitType type) {
		return this.payload.level() < type.minLevel();
	}

	private boolean religionLocked(RecruitType type) {
		return !type.religionAllows(ProvinceReligion.byId(this.payload.religion()));
	}

	private Component lockTip(RecruitType type, boolean levelLocked, boolean religionLocked) {
		Component name = Component.translatable(type.translationKey());
		if (!levelLocked && !religionLocked) {
			return name;
		}
		Component level = Component.translatable("level.nomos-city." + type.minLevel());
		if (levelLocked && religionLocked && type.requiredReligion() != null) {
			return Component.translatable("gui.nomos-city.locked_both", level, Component.translatable(type.requiredReligion().translationKey()));
		}
		if (religionLocked && type.requiredReligion() != null) {
			return Component.translatable("gui.nomos-city.locked_religion", Component.translatable(type.requiredReligion().translationKey()));
		}
		return Component.translatable("gui.nomos-city.locked", level);
	}

	private RecruitType selected() {
		RecruitType[] types = RecruitType.values();
		if (this.typeIndex < 0 || this.typeIndex >= types.length) {
			return null;
		}
		return types[this.typeIndex];
	}

	private int freeSlots() {
		return Math.max(0, this.payload.cap() - this.payload.pending());
	}

	private int workerSlots() {
		return Math.max(0, this.payload.workerCap() - this.payload.workerPending());
	}

	private int maxTypeScroll() {
		return Math.max(0, RecruitType.values().length - VISIBLE_TYPES);
	}

	private int maxOrderScroll() {
		return Math.max(0, this.payload.orders().size() - this.orderViewport);
	}

	private Component religionName() {
		return Component.translatable(ProvinceReligion.byId(this.payload.religion()).translationKey());
	}

	private String levelKey() {
		return "level.nomos-city." + Mth.clamp(this.payload.level(), 0, 5);
	}

	private static String trimNumber(float value) {
		int rounded = Math.round(value * 10.0F);
		if (rounded % 10 == 0) {
			return Integer.toString(rounded / 10);
		}
		return (rounded / 10) + "." + Math.abs(rounded % 10);
	}

	private void layoutWorkers() {
		this.orderViewport = this.height < 430 ? 2 : 3;
		int cursor = 36;
		this.workerHireY = cursor;
		cursor += 78;
		this.workerOrderY = cursor;
		int orders = this.payload.workerOrders().size();
		int shown = orders == 0 ? 0 : Math.min(this.orderViewport, orders);
		if (shown > 0) {
			cursor += shown * ORDER_HEIGHT + GAP;
		}
		this.shopY = cursor;
		cursor += 16 + shopGridHeight() + 28;
		this.panelHeight = cursor + 8;
		this.panelLeft = (this.width - PANEL_WIDTH) / 2;
		int limit = this.height - 8;
		if (this.panelHeight >= limit) {
			this.panelTop = 4;
		} else {
			this.panelTop = Math.max(4, (this.height - this.panelHeight) / 2);
		}
		if (this.panelTop + this.panelHeight > limit) {
			this.panelTop = Math.max(4, limit - this.panelHeight);
		}
	}

	private void clampWorkers() {
		WorkerRecruit[] types = WorkerRecruit.values();
		this.workerIndex = Mth.clamp(this.workerIndex, 0, types.length - 1);
		int slots = workerSlots();
		int max = Math.max(1, Math.min(64, slots));
		this.workerCount = Mth.clamp(this.workerCount, 1, max);
		SupplyOffer[] offers = SupplyOffer.values();
		this.supplyIndex = Mth.clamp(this.supplyIndex, 0, offers.length - 1);
		this.supplyCount = Mth.clamp(this.supplyCount, 1, 64);
		this.workerOrderScroll = Mth.clamp(this.workerOrderScroll, 0, maxWorkerOrderScroll());
	}

	private int maxWorkerOrderScroll() {
		return Math.max(0, this.payload.workerOrders().size() - this.orderViewport);
	}

	private void addWorkerWidgets() {
		int x = this.panelLeft + 8;
		int controls = this.panelTop + this.workerHireY + 28;
		this.workerMinus = this.addRenderableWidget(new GuiButton(x, controls, 20, 20, Component.literal("-"), button ->
			this.workerCount = Math.max(1, this.workerCount - 1)));
		this.workerPlus = this.addRenderableWidget(new GuiButton(x + 48, controls, 20, 20, Component.literal("+"), button -> {
			int slots = Math.max(1, Math.min(64, workerSlots()));
			this.workerCount = Math.min(slots, this.workerCount + 1);
		}));
		this.workerHire = this.addRenderableWidget(new GuiButton(x + 76, controls, 90, 20, Component.translatable("gui.nomos-city.hire"), button -> {
			WorkerRecruit type = selectedWorker();
			if (type != null) {
				send("hire_worker", type.id(), this.workerCount);
			}
		}));
		int shown = Math.min(this.orderViewport, Math.max(0, this.payload.workerOrders().size() - this.workerOrderScroll));
		for (int i = 0; i < shown; i++) {
			ProvinceScreenPayload.OrderView order = this.payload.workerOrders().get(this.workerOrderScroll + i);
			int row = this.panelTop + this.workerOrderY + i * ORDER_HEIGHT + 8;
			int buttonX = this.panelLeft + PANEL_WIDTH - 50;
			Button emerald = new GuiButton(buttonX, row, 18, 18, Component.empty(), button -> send("rush_emerald", order.id(), 0))
				.withTooltip(Tooltip.create(Component.translatable("gui.nomos-city.rush_emerald_tip", this.payload.secondsPerValue())));
			Button food = new GuiButton(buttonX + 22, row, 18, 18, Component.empty(), button -> send("rush_food", order.id(), 0))
				.withTooltip(Tooltip.create(Component.translatable(
					"gui.nomos-city.rush_food_tip",
					this.payload.secondsPerValue(),
					trimNumber(this.payload.rushChunkTimes10() / 10.0F)
				)));
			this.rushEmeralds.add(this.addRenderableWidget(emerald));
			this.rushFoods.add(this.addRenderableWidget(food));
		}
		int shopControls = this.panelTop + this.shopY + 16 + shopGridHeight();
		this.supplyMinus = this.addRenderableWidget(new GuiButton(x, shopControls, 20, 20, Component.literal("-"), button ->
			this.supplyCount = Math.max(1, this.supplyCount - 1)));
		this.supplyPlus = this.addRenderableWidget(new GuiButton(x + 48, shopControls, 20, 20, Component.literal("+"), button ->
			this.supplyCount = Math.min(64, this.supplyCount + 1)));
		this.supplyBuy = this.addRenderableWidget(new GuiButton(x + 76, shopControls, 90, 20, Component.translatable("gui.nomos-city.buy"), button -> {
			SupplyOffer offer = selectedSupply();
			if (offer != null) {
				send("buy_supply", offer.id(), this.supplyCount);
			}
		}));
		this.addRenderableWidget(new GuiButton(this.panelLeft + PANEL_WIDTH - 78, this.panelTop + 6, 70, 18,
			Component.translatable("gui.nomos-city.back"), button -> {
				this.page = 0;
				this.rebuild();
			}));
	}

	private void updateWorkerButtons() {
		if (this.workerMinus != null) {
			this.workerMinus.active = this.workerCount > 1;
		}
		if (this.workerPlus != null) {
			this.workerPlus.active = this.workerCount < Math.max(1, Math.min(64, workerSlots()));
		}
		if (this.workerHire != null) {
			this.workerHire.active = selectedWorker() != null && workerSlots() > 0;
		}
		if (this.supplyMinus != null) {
			this.supplyMinus.active = this.supplyCount > 1;
		}
		if (this.supplyPlus != null) {
			this.supplyPlus.active = this.supplyCount < 64;
		}
		if (this.supplyBuy != null) {
			this.supplyBuy.active = selectedSupply() != null;
		}
	}

	private void renderWorkers(GuiGraphics graphics, int mouseX, int mouseY) {
		int x = this.panelLeft + 8;
		int y = this.panelTop + 8;
		graphics.drawString(this.font, Component.translatable("gui.nomos-city.workers_page"), x, y, GuiStyle.TITLE, false);
		y += 16;
		ProvinceWidgets.drawGarrison(graphics, x, y, 180, 8, this.payload.workerCap(), this.payload.workerPending(), 0);
		graphics.drawString(this.font, Component.translatable("gui.nomos-city.worker_queue", this.payload.workerPending(), this.payload.workerCap()), x + 186, y, GuiStyle.INK, false);
		WorkerRecruit selected = selectedWorker();
		int cardY = this.panelTop + this.workerHireY;
		WorkerRecruit[] types = WorkerRecruit.values();
		for (int i = 0; i < types.length; i++) {
			int cx = x + i * (CARD + 4);
			boolean chosen = i == this.workerIndex;
			graphics.fill(cx, cardY, cx + CARD, cardY + CARD, GuiStyle.BUTTON);
			graphics.renderOutline(cx, cardY, CARD, CARD, chosen ? GuiStyle.FRAME_GOLD_HI : GuiStyle.FRAME_SAKURA);
			graphics.renderItem(workerIcon(types[i]), cx + 3, cardY + 3);
			if (mouseX >= cx && mouseX < cx + CARD && mouseY >= cardY && mouseY < cardY + CARD) {
				this.hoverTip = Component.translatable(types[i].translationKey());
			}
		}
		if (selected != null) {
			int nameX = x + types.length * (CARD + 4) + 4;
			graphics.drawString(this.font, Component.translatable(selected.translationKey()), nameX, cardY + 6, GuiStyle.TITLE, false);
		}
		graphics.drawString(this.font, Component.translatable("gui.nomos-city.count", this.workerCount), x + 24, this.panelTop + this.workerHireY + 34, GuiStyle.TITLE, false);
		if (selected != null) {
			this.drawHireCost(graphics, x, this.panelTop + this.workerHireY + 56, selected.coinCost() * this.workerCount, selected.value() * this.workerCount);
		}
		this.renderOrderList(graphics, this.payload.workerOrders(), this.workerOrderScroll, this.workerOrderY, true);
		graphics.drawString(this.font, Component.translatable("gui.nomos-city.shop"), x, this.panelTop + this.shopY, GuiStyle.TITLE, false);
		SupplyOffer[] offers = SupplyOffer.values();
		int shopCardY = this.panelTop + this.shopY + 16;
		for (int i = 0; i < offers.length; i++) {
			int col = i % 5;
			int row = i / 5;
			int cx = x + col * (CARD + 6);
			int cy = shopCardY + row * (CARD + 4);
			boolean chosen = i == this.supplyIndex;
			graphics.fill(cx, cy, cx + CARD, cy + CARD, GuiStyle.BUTTON);
			graphics.renderOutline(cx, cy, CARD, CARD, chosen ? GuiStyle.FRAME_GOLD_HI : GuiStyle.FRAME_SAKURA);
			ItemStack icon = supplyIcon(offers[i]);
			graphics.renderItem(icon, cx + 3, cy + 3);
			if (mouseX >= cx && mouseX < cx + CARD && mouseY >= cy && mouseY < cy + CARD) {
				this.hoverTip = Component.translatable(offers[i].translationKey());
				this.hoverStack = icon;
			}
		}
		SupplyOffer offer = selectedSupply();
		int costY = this.panelTop + this.shopY + 16 + shopGridHeight() + 6;
		graphics.drawString(this.font, Component.translatable("gui.nomos-city.count", this.supplyCount), x + 24, costY, GuiStyle.TITLE, false);
		if (offer != null) {
			int coins = offer.coinCost() * this.supplyCount;
			boolean coinsOk = this.minecraft.player != null && Payments.countCopper(this.minecraft.player.getInventory()) >= coins;
			int cursor = x + 180;
			for (Coins.Part part : Coins.parts(coins)) {
				graphics.renderItem(new ItemStack(part.item()), cursor, costY - 4);
				String amount = Integer.toString(part.count());
				graphics.drawString(this.font, amount, cursor + 18, costY, coinsOk ? GuiStyle.INK : 0xFFE07070, false);
				cursor += 22 + this.font.width(amount);
			}
		}
	}

	private void drawHireCost(GuiGraphics graphics, int x, int costY, int coins, int value) {
		float food = value * (this.payload.saturationTimes10() / 10.0F);
		int seconds = value * this.payload.secondsPerValue();
		boolean coinsOk = this.minecraft.player != null && Payments.countCopper(this.minecraft.player.getInventory()) >= coins;
		float haveFood = this.payload.granarySaturationTimes10() / 10.0F;
		if (this.minecraft.player != null) {
			haveFood += Payments.availableFood(this.minecraft.player.getInventory(), this.payload.minFoodTimes10() / 10.0F);
		}
		boolean foodOk = haveFood + 0.001F >= food;
		int cursor = x;
		for (Coins.Part part : Coins.parts(coins)) {
			graphics.renderItem(new ItemStack(part.item()), cursor, costY - 4);
			String amount = Integer.toString(part.count());
			graphics.drawString(this.font, amount, cursor + 18, costY, coinsOk ? GuiStyle.INK : 0xFFE07070, false);
			cursor += 22 + this.font.width(amount);
		}
		cursor += 6;
		graphics.renderItem(new ItemStack(Items.BREAD), cursor, costY - 4);
		graphics.drawString(this.font, Integer.toString(Math.round(food)), cursor + 18, costY, foodOk ? GuiStyle.INK : 0xFFE07070, false);
		graphics.drawString(this.font, ProvinceWidgets.formatTime(seconds), cursor + 48, costY, GuiStyle.INK, false);
	}

	private void renderOrderList(GuiGraphics graphics, List<ProvinceScreenPayload.OrderView> orders, int scroll, int orderY, boolean workers) {
		int shown = Math.min(this.orderViewport, Math.max(0, orders.size() - scroll));
		int x = this.panelLeft + 8;
		for (int i = 0; i < shown; i++) {
			ProvinceScreenPayload.OrderView order = orders.get(scroll + i);
			int row = this.panelTop + orderY + i * ORDER_HEIGHT;
			graphics.fill(x, row, this.panelLeft + PANEL_WIDTH - 8, row + ORDER_HEIGHT - 4, GuiStyle.ROW);
			if (workers) {
				WorkerRecruit type = WorkerRecruit.byId(order.typeId());
				if (type != null) {
					graphics.renderItem(workerIcon(type), x + 2, row + 2);
				}
			}
			float left = Math.max(0.0F, order.secondsLeft() - (System.currentTimeMillis() - this.receivedAt) / 1000.0F);
			Component name = Component.translatable(workers ? workerNameKey(order.typeId()) : "recruit.nomos-city." + order.typeId());
			graphics.drawString(this.font, Component.translatable("gui.nomos-city.order_card", name, order.count()), x + 22, row + 4, GuiStyle.INK, false);
			String buyer = order.buyer() == null || order.buyer().isEmpty() ? "—" : order.buyer();
			graphics.drawString(this.font, Component.literal(this.font.plainSubstrByWidth(buyer, 120)), x + 180, row + 4, GuiStyle.INK_MUTED, false);
			int base = Math.max(1, order.baseSeconds());
			float progress = 1.0F - Mth.clamp(left / base, 0.0F, 1.0F);
			ProvinceWidgets.drawProgress(graphics, x + 22, row + 16, PANEL_WIDTH - 90, 8, progress);
			graphics.drawString(this.font, ProvinceWidgets.formatTime(left), x + 26, row + 16, GuiStyle.TITLE, true);
		}
		for (int i = 0; i < this.rushEmeralds.size() && i < shown; i++) {
			Button emerald = this.rushEmeralds.get(i);
			Button food = this.rushFoods.get(i);
			graphics.renderItem(new ItemStack(Items.EMERALD), emerald.getX() + 1, emerald.getY() + 1);
			graphics.renderItem(new ItemStack(Items.BREAD), food.getX() + 1, food.getY() + 1);
		}
	}

	private boolean clickWorker(double mouseX, double mouseY) {
		int cardY = this.panelTop + this.workerHireY;
		int cardsX = this.panelLeft + 8;
		if (mouseY < cardY || mouseY >= cardY + CARD) {
			return false;
		}
		int local = (int) mouseX - cardsX;
		if (local < 0) {
			return false;
		}
		int slot = local / (CARD + 4);
		if (slot < 0 || slot >= WorkerRecruit.values().length || local % (CARD + 4) >= CARD) {
			return false;
		}
		this.workerIndex = slot;
		return true;
	}

	private boolean clickSupply(double mouseX, double mouseY) {
		int originX = this.panelLeft + 8;
		int originY = this.panelTop + this.shopY + 16;
		if (mouseX < originX || mouseY < originY) {
			return false;
		}
		int col = (int) (mouseX - originX) / (CARD + 6);
		int row = (int) (mouseY - originY) / (CARD + 4);
		if (col < 0 || row < 0 || col >= 5) {
			return false;
		}
		int localX = (int) (mouseX - originX) % (CARD + 6);
		int localY = (int) (mouseY - originY) % (CARD + 4);
		if (localX >= CARD || localY >= CARD) {
			return false;
		}
		int index = row * 5 + col;
		if (index >= SupplyOffer.values().length) {
			return false;
		}
		this.supplyIndex = index;
		return true;
	}

	private WorkerRecruit selectedWorker() {
		WorkerRecruit[] types = WorkerRecruit.values();
		if (this.workerIndex < 0 || this.workerIndex >= types.length) {
			return null;
		}
		return types[this.workerIndex];
	}

	private SupplyOffer selectedSupply() {
		SupplyOffer[] offers = SupplyOffer.values();
		if (this.supplyIndex < 0 || this.supplyIndex >= offers.length) {
			return null;
		}
		return offers[this.supplyIndex];
	}

	private static String workerNameKey(String id) {
		WorkerRecruit type = WorkerRecruit.byId(id);
		return type == null ? id : type.translationKey();
	}

	private static int shopRows() {
		return Math.max(1, (SupplyOffer.values().length + 4) / 5);
	}

	private static int shopGridHeight() {
		return shopRows() * (CARD + 4);
	}

	private static ItemStack workerIcon(WorkerRecruit type) {
		return switch (type) {
			case MINER -> new ItemStack(Items.IRON_PICKAXE);
			case FARMER -> new ItemStack(Items.IRON_HOE);
			case LUMBERJACK -> new ItemStack(Items.IRON_AXE);
			case COURIER -> new ItemStack(Items.BUNDLE);
			case CHICKEN -> new ItemStack(Items.EGG);
			case COW -> new ItemStack(Items.BEEF);
			case SHEEP -> new ItemStack(Items.WHITE_WOOL);
			case PIG -> new ItemStack(Items.PORKCHOP);
			case BUILDER -> modItem("zk-workers:builder_hammer", Items.SCAFFOLDING);
			case SMELTER -> modItem("zk-workers:smelter_block", Items.FURNACE);
			case FISHER -> new ItemStack(Items.FISHING_ROD);
			case CRAFTER -> new ItemStack(Items.CRAFTING_TABLE);
		};
	}

	private static ItemStack modItem(String id, Item fallback) {
		ResourceLocation location = ResourceLocation.parse(id);
		if (!BuiltInRegistries.ITEM.containsKey(location)) {
			return new ItemStack(fallback);
		}
		return new ItemStack(BuiltInRegistries.ITEM.get(location));
	}

	private static ItemStack supplyIcon(SupplyOffer offer) {
		ResourceLocation id = ResourceLocation.parse(offer.itemId());
		if (!BuiltInRegistries.ITEM.containsKey(id)) {
			return new ItemStack(Items.PAPER);
		}
		return new ItemStack(BuiltInRegistries.ITEM.get(id));
	}

	private void layoutMarket() {
		int rows = Math.max(1, (marketCards().size() + 4) / 5);
		int cursor = 28;
		this.marketGridY = cursor;
		cursor += rows * (CARD + 4) + 8;
		this.marketControlsY = cursor;
		cursor += 24;
		this.panelHeight = cursor + 8;
		this.panelLeft = (this.width - PANEL_WIDTH) / 2;
		int limit = this.height - 8;
		if (this.panelHeight >= limit) {
			this.panelTop = 4;
		} else {
			this.panelTop = Math.max(4, (this.height - this.panelHeight) / 2);
		}
		if (this.panelTop + this.panelHeight > limit) {
			this.panelTop = Math.max(4, limit - this.panelHeight);
		}
	}

	private void clampMarket() {
		List<MarketCard> cards = marketCards();
		this.marketIndex = cards.isEmpty() ? 0 : Mth.clamp(this.marketIndex, 0, cards.size() - 1);
		this.marketCount = Mth.clamp(this.marketCount, 1, 64);
	}

	private void addMarketWidgets() {
		int x = this.panelLeft + 8;
		int controls = this.panelTop + this.marketControlsY;
		this.marketMinus = this.addRenderableWidget(new GuiButton(x, controls, 20, 20, Component.literal("-"), button ->
			this.marketCount = Math.max(1, this.marketCount - 1)));
		this.marketPlus = this.addRenderableWidget(new GuiButton(x + 48, controls, 20, 20, Component.literal("+"), button ->
			this.marketCount = Math.min(64, this.marketCount + 1)));
		this.marketBuy = this.addRenderableWidget(new GuiButton(x + 76, controls, 90, 20, Component.translatable("gui.nomos-city.buy"), button -> {
			MarketCard card = selectedMarket();
			if (card != null) {
				send(card.action(), card.arg(), this.marketCount);
			}
		}));
		this.addRenderableWidget(new GuiButton(this.panelLeft + PANEL_WIDTH - 78, this.panelTop + 6, 70, 18,
			Component.translatable("gui.nomos-city.back"), button -> {
				this.page = 0;
				this.rebuild();
			}));
	}

	private void updateMarketButtons() {
		if (this.marketMinus != null) {
			this.marketMinus.active = this.marketCount > 1;
		}
		if (this.marketPlus != null) {
			this.marketPlus.active = this.marketCount < 64;
		}
		if (this.marketBuy != null) {
			this.marketBuy.active = selectedMarket() != null;
		}
	}

	private void renderMarket(GuiGraphics graphics, int mouseX, int mouseY) {
		int x = this.panelLeft + 8;
		graphics.drawString(this.font, Component.translatable("gui.nomos-city.market"), x, this.panelTop + 8, GuiStyle.TITLE, false);
		List<MarketCard> cards = marketCards();
		int originY = this.panelTop + this.marketGridY;
		for (int i = 0; i < cards.size(); i++) {
			int col = i % 5;
			int row = i / 5;
			int cx = x + col * (CARD + 6);
			int cy = originY + row * (CARD + 4);
			boolean chosen = i == this.marketIndex;
			graphics.fill(cx, cy, cx + CARD, cy + CARD, GuiStyle.BUTTON);
			graphics.renderOutline(cx, cy, CARD, CARD, chosen ? GuiStyle.FRAME_GOLD_HI : GuiStyle.FRAME_SAKURA);
			ItemStack icon = cards.get(i).icon();
			graphics.renderItem(icon, cx + 3, cy + 3);
			if (mouseX >= cx && mouseX < cx + CARD && mouseY >= cy && mouseY < cy + CARD) {
				this.hoverTip = cards.get(i).name();
				this.hoverStack = icon;
			}
		}
		graphics.drawString(this.font, Component.translatable("gui.nomos-city.count", this.marketCount), x + 24, this.panelTop + this.marketControlsY + 6, GuiStyle.TITLE, false);
		MarketCard card = selectedMarket();
		if (card != null) {
			int coins = card.coinCost() * this.marketCount;
			boolean coinsOk = this.minecraft.player != null && Payments.countCopper(this.minecraft.player.getInventory()) >= coins;
			int cursor = x + 180;
			int costY = this.panelTop + this.marketControlsY + 6;
			for (Coins.Part part : Coins.parts(coins)) {
				graphics.renderItem(new ItemStack(part.item()), cursor, costY - 4);
				String amount = Integer.toString(part.count());
				graphics.drawString(this.font, amount, cursor + 18, costY, coinsOk ? GuiStyle.INK : 0xFFE07070, false);
				cursor += 22 + this.font.width(amount);
			}
		}
	}

	private boolean clickMarket(double mouseX, double mouseY) {
		List<MarketCard> cards = marketCards();
		int originX = this.panelLeft + 8;
		int originY = this.panelTop + this.marketGridY;
		if (mouseX < originX || mouseY < originY) {
			return false;
		}
		int col = (int) (mouseX - originX) / (CARD + 6);
		int row = (int) (mouseY - originY) / (CARD + 4);
		if (col < 0 || row < 0 || col >= 5) {
			return false;
		}
		int localX = (int) (mouseX - originX) % (CARD + 6);
		int localY = (int) (mouseY - originY) % (CARD + 4);
		if (localX >= CARD || localY >= CARD) {
			return false;
		}
		int index = row * 5 + col;
		if (index >= cards.size()) {
			return false;
		}
		this.marketIndex = index;
		return true;
	}

	private List<MarketCard> marketCards() {
		List<MarketCard> cards = new ArrayList<>();
		for (ResourceOffer offer : ResourceOffer.available()) {
			Item item = offer.item();
			if (item == null) {
				continue;
			}
			cards.add(new MarketCard(new ItemStack(item), Component.translatable(offer.translationKey()), offer.coinCost(), "buy_resource", offer.id()));
		}
		ItemStack dye = this.payload.factionDye();
		if (dye != null && !dye.isEmpty()) {
			ItemStack icon = dye.copyWithCount(1);
			cards.add(new MarketCard(icon, icon.getHoverName(), 5, "buy_faction_dye", ""));
		}
		ItemStack banner = this.payload.factionBanner();
		if (banner != null && !banner.isEmpty()) {
			ItemStack icon = banner.copyWithCount(1);
			cards.add(new MarketCard(icon, icon.getHoverName(), Coins.COPPER, "buy_faction_banner", ""));
		}
		return cards;
	}

	private MarketCard selectedMarket() {
		List<MarketCard> cards = marketCards();
		if (this.marketIndex < 0 || this.marketIndex >= cards.size()) {
			return null;
		}
		return cards.get(this.marketIndex);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private record MarketCard(ItemStack icon, Component name, int coinCost, String action, String arg) {
	}

	private record EditBoxHolder(net.minecraft.client.gui.components.EditBox box) {
	}
}
