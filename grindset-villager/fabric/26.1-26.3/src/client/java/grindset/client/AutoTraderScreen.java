package grindset.client;

import grindset.money.Money;
import grindset.auto.AutoTraderMenu;
import grindset.auto.AutoTraderSelectPayload;
import grindset.auto.AutoTraderViewPayload;
import grindset.auto.Status;
import grindset.registry.RegistryMenu;
import grindset.registry.TradeRow;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** 자동 거래기 화면. 위에서 거래를 고르고, 가운데에서 재료와 결과를 다루고, 아래에서 돈을 꺼낸다. */
public class AutoTraderScreen extends AbstractContainerScreen<AutoTraderMenu> {
	private static final int WIDTH = 228;
	private static final int HEIGHT = 232;
	private static final int LIST_TOP = 18;
	private static final int LIST_ROWS = 4;
	private static final int STATUS_TOP = 118;
	private static final int BUTTON_TOP = 130;
	private static final int BUTTON_HEIGHT = 16;
	private static final int MONEY_LEFT = 176;
	private static final int TRADING_COLOR = 0xFF207A20;
	private static final int STOPPED_COLOR = 0xFFA02020;
	private final List<MoneyButton> moneyButtons = new ArrayList<>();
	private RegistryList list;
	private Button withdrawAll;
	private Button clear;
	private Button nextRegistry;

	private record MoneyButton(Money.Unit unit, Button button) {
	}

	public AutoTraderScreen(final AutoTraderMenu menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		menu.onChanged(this::update);
	}

	@Override
	protected void init() {
		super.init();
		this.list = this.addRenderableWidget(new RegistryList(
			this.leftPos + 8, this.topPos + LIST_TOP, WIDTH - 16, LIST_ROWS * RegistryList.ROW_HEIGHT, new RegistryList.Actions() {
				@Override
				public void select(final TradeRow row) {
					TradeRow.Part part = row.best();
					ClientPlayNetworking.send(new AutoTraderSelectPayload(AutoTraderScreen.this.menu.containerId, part.villager(), part.index()));
				}

				@Override
				public void trade(final TradeRow row, final boolean many) {
				}

				@Override
				public void remove(final UUID villager) {
				}

				@Override
				public Component hint() {
					return Component.translatable("gui.grindset_villager.auto.select_hint");
				}
			}
		));

		this.moneyButtons.clear();
		int x = this.leftPos + 8;
		List<Money.Unit> units = Money.get().units();
		for (int i = 0; i < units.size(); i++) {
			int index = i;
			Money.Unit unit = units.get(i);
			// 언어마다 이름 길이가 달라서 글자 대신 그림을 넣고, 이름은 설명과 음성 안내에 쓴다
			Component name = unit.stack(1).getHoverName();
			Button button = Button.builder(Component.empty(), pressed ->
					this.press(AutoTraderMenu.withdrawButton(index, this.minecraft.hasShiftDown())))
				.bounds(x, this.topPos + BUTTON_TOP, 34, BUTTON_HEIGHT)
				.tooltip(Tooltip.create(Component.translatable("gui.grindset_villager.auto.withdraw.tooltip", name)))
				.createNarration(original -> Component.translatable("gui.grindset_villager.auto.withdraw.tooltip", name))
				.build();
			this.moneyButtons.add(new MoneyButton(unit, this.addRenderableWidget(button)));
			x += 36;
		}

		this.withdrawAll = this.addButton("withdraw_all", AutoTraderMenu.WITHDRAW_ALL, 116, BUTTON_TOP, 56);
		this.clear = this.addButton("clear", AutoTraderMenu.CLEAR_TRADE, 176, BUTTON_TOP, 44);
		this.nextRegistry = this.addButton("next_registry", AutoTraderMenu.NEXT_REGISTRY, 176, 96, 44);
		this.update();
	}

	private Button addButton(final String name, final int id, final int x, final int y, final int width) {
		String key = "gui.grindset_villager.auto." + name;
		return this.addRenderableWidget(Button.builder(Component.translatable(key), button -> this.press(id))
			.bounds(this.leftPos + x, this.topPos + y, width, BUTTON_HEIGHT)
			.tooltip(Tooltip.create(Component.translatable(key + ".tooltip")))
			.build());
	}

	private void press(final int id) {
		this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
	}

	private void update() {
		if (this.list == null) {
			return;
		}

		AutoTraderViewPayload view = this.menu.view();
		List<TradeRow> rows = TradeRow.merge(this.menu.sellers());
		this.list.setLines(rows.stream().map(RegistryList.Line::of).toList());
		this.list.mark(view.trade().flatMap(trade -> rows.stream().filter(row -> TradeRow.isSameTrade(row.best().offer(), trade)).findFirst()).orElse(null));
		this.moneyButtons.forEach(entry -> entry.button().active = view.balance() >= entry.unit().value());
		this.withdrawAll.active = view.balance() > 0;
		this.clear.active = view.trade().isPresent();
		this.nextRegistry.visible = view.registries() > 1;
	}

	/** 26.4 전에는 게임이 마우스 휠을 목록에 전하지 않는다. */
	@Override
	public boolean mouseScrolled(final double x, final double y, final double scrollX, final double scrollY) {
		return this.list.isMouseOver(x, y) && this.list.mouseScrolled(x, y, scrollX, scrollY) || super.mouseScrolled(x, y, scrollX, scrollY);
	}

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		Panel.extract(graphics, this.leftPos, this.topPos, WIDTH, HEIGHT, this.menu.slots);
		// 비어 있는 돈 칸은 무엇을 넣는 곳인지 알려 준다
		if (this.menu.getSlot(6).getItem().isEmpty()) {
			graphics.fakeItem(Money.get().payout().stack(1), this.leftPos + AutoTraderMenu.MONEY_SLOT_LEFT, this.topPos + AutoTraderMenu.SLOT_TOP);
			graphics.fill(
				this.leftPos + AutoTraderMenu.MONEY_SLOT_LEFT, this.topPos + AutoTraderMenu.SLOT_TOP,
				this.leftPos + AutoTraderMenu.MONEY_SLOT_LEFT + 16, this.topPos + AutoTraderMenu.SLOT_TOP + 16, 0xA08B8B8B
			);
		}
	}

	@Override
	protected void extractLabels(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
		AutoTraderViewPayload view = this.menu.view();
		graphics.text(this.font, this.title, 8, 6, Panel.TEXT_COLOR, false);
		if (this.menu.sellers().isEmpty()) {
			String key = view.registries() == 0 ? "no_registry" : "no_villagers";
			graphics.centeredText(this.font, Component.translatable("gui.grindset_villager.auto." + key), WIDTH / 2, LIST_TOP + 32, Panel.EMPTY_TEXT_COLOR);
		}

		graphics.text(this.font, "→", 67, AutoTraderMenu.SLOT_TOP + 4, Panel.TEXT_COLOR, false);
		boolean trading = view.status() == Status.TRADING;
		Component status = view.trade().isPresent() ? view.status().text() : Component.translatable("gui.grindset_villager.auto.choose");
		graphics.text(this.font, status, 8, STATUS_TOP, trading ? TRADING_COLOR : STOPPED_COLOR, false);
		for (MoneyButton entry : this.moneyButtons) {
			graphics.fakeItem(entry.unit().stack(1), entry.button().getX() - this.leftPos + 9, BUTTON_TOP);
		}

		Panel.extractMoney(graphics, this.font, view.balance(), MONEY_LEFT, RegistryMenu.INVENTORY_TOP);
		graphics.text(this.font, Component.translatable("gui.grindset_villager.auto.xp", view.xp()), MONEY_LEFT, RegistryMenu.INVENTORY_TOP + 60, Panel.TEXT_COLOR, false);
	}
}
