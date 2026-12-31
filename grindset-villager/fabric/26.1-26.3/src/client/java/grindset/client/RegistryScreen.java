package grindset.client;

import grindset.money.Money;
import grindset.registry.RegistryBook;
import grindset.registry.RegistryMenu;
import grindset.registry.RegistryRemovePayload;
import grindset.registry.RegistryTradePayload;
import grindset.registry.Seller;
import grindset.registry.TradeRow;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.trading.MerchantOffer;

/** 등록한 주민들의 거래를 모아 보는 화면. 합쳐 보기와 주민별 보기를 오간다. */
public class RegistryScreen extends AbstractContainerScreen<RegistryMenu> {
	private static final int WIDTH = 228;
	private static final int HEIGHT = 232;
	private static final int LIST_TOP = 37;
	private static final int LIST_ROWS = 6;
	private static final int BUTTON_TOP = 19;
	private static final int BUTTON_HEIGHT = 16;
	private static final int MONEY_LEFT = 176;
	private final Inventory inventory;
	private boolean merged = true;
	private Filter filter = Filter.ALL;
	private String searchText = "";
	private RegistryList list;
	private EditBox search;
	private Button once;
	private Button many;
	/** 누르고 있는 동안 되풀이해서 거래하지 않게 한다. */
	private boolean keyHeld;

	private enum Filter {
		ALL,
		/** 돈을 내고 물건을 받는 거래. */
		BUY,
		/** 물건을 내고 돈을 받는 거래. */
		SELL;

		private boolean accepts(final MerchantOffer offer) {
			return this == ALL || Money.get().isMoney(offer.getResult()) == (this == SELL);
		}
	}

	public RegistryScreen(final RegistryMenu menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title, WIDTH, HEIGHT);
		this.inventory = inventory;
		menu.onSellersChanged(this::updateList);
	}

	@Override
	protected void init() {
		super.init();
		int top = this.topPos + BUTTON_TOP;
		this.addRenderableWidget(Button.builder(this.viewLabel(), button -> {
			this.merged = !this.merged;
			button.setMessage(this.viewLabel());
			this.updateList();
		}).bounds(this.leftPos + 8, top, 66, BUTTON_HEIGHT).build());
		this.addRenderableWidget(Button.builder(this.filterLabel(), button -> {
			this.filter = Filter.values()[(this.filter.ordinal() + 1) % Filter.values().length];
			button.setMessage(this.filterLabel());
			this.updateList();
		}).bounds(this.leftPos + 76, top, 44, BUTTON_HEIGHT).build());
		this.once = this.addRenderableWidget(this.tradeButton("once", false, this.leftPos + 126, 44));
		this.many = this.addRenderableWidget(this.tradeButton("many", true, this.leftPos + 172, 48));

		Component hint = Component.translatable("gui.grindset_villager.registry.search");
		this.search = this.addRenderableWidget(new EditBox(this.font, this.leftPos + 126, this.topPos + 4, 94, 12, hint) {
			/** 26.4 전에는 글자를 쓰는 중에도 인벤토리 키가 화면을 닫는다. */
			@Override
			public boolean keyPressed(final KeyEvent event) {
				return super.keyPressed(event) || this.canConsumeInput() && !event.isEscape() && !event.isCycleFocus();
			}
		});
		this.search.setHint(hint);
		this.search.setValue(this.searchText);
		this.search.setResponder(text -> {
			this.searchText = text;
			this.updateList();
		});

		RegistryList old = this.list;
		this.list = this.addRenderableWidget(new RegistryList(
			this.leftPos + 8, this.topPos + LIST_TOP, WIDTH - 16, LIST_ROWS * RegistryList.ROW_HEIGHT, new RegistryList.Actions() {
				@Override
				public void trade(final TradeRow row, final boolean many) {
					RegistryScreen.this.trade(row, many);
				}

				@Override
				public void remove(final UUID villager) {
					ClientPlayNetworking.send(new RegistryRemovePayload(RegistryScreen.this.menu.containerId, villager));
				}
			}
		));
		this.list.copyStateFrom(old);
		this.updateList();
	}

	private Button tradeButton(final String name, final boolean many, final int x, final int width) {
		return Button.builder(Component.translatable("gui.grindset_villager.registry." + name), button -> this.tradeSelected(many))
			.bounds(x, this.topPos + BUTTON_TOP, width, BUTTON_HEIGHT)
			.build();
	}

	private Component viewLabel() {
		return Component.translatable("gui.grindset_villager.registry." + (this.merged ? "view_merged" : "view_villagers"));
	}

	private Component filterLabel() {
		return Component.translatable("gui.grindset_villager.registry.filter." + this.filter.name().toLowerCase(Locale.ROOT));
	}

	private void updateList() {
		if (this.list == null) {
			return;
		}

		List<RegistryList.Line> lines = new ArrayList<>();
		List<Seller> sellers = this.menu.sellers();
		if (this.merged) {
			TradeRow.merge(sellers).stream().filter(this::isShown).map(RegistryList.Line::of).forEach(lines::add);
		} else {
			boolean filtered = this.filter != Filter.ALL || !this.searchText.isBlank();
			for (int i = 0; i < sellers.size(); i++) {
				List<RegistryList.Line> trades = TradeRow.of(sellers.get(i)).stream().filter(this::isShown).map(RegistryList.Line::of).toList();
				if (!trades.isEmpty() || !filtered) {
					lines.add(new RegistryList.Line(sellers.get(i), i + 1, null));
					lines.addAll(trades);
				}
			}
		}

		this.list.setLines(lines);
	}

	private boolean isShown(final TradeRow row) {
		MerchantOffer offer = row.best().offer();
		String wanted = this.searchText.strip().toLowerCase(Locale.ROOT);
		return this.filter.accepts(offer)
			&& (wanted.isEmpty()
				|| List.of(offer.getResult(), offer.getCostA(), offer.getCostB())
					.stream()
					.filter(stack -> !stack.isEmpty())
					.flatMap(stack -> getTooltipFromItem(this.minecraft, stack).stream())
					.anyMatch(line -> line.getString().toLowerCase(Locale.ROOT).contains(wanted)));
	}

	// ---- 거래 ----

	private void tradeSelected(final boolean many) {
		TradeRow row = this.list.selected();
		if (row != null) {
			this.trade(row, many);
		}
	}

	private void trade(final TradeRow row, final boolean many) {
		TradeRow.Part part = row.best();
		if (!part.offer().isOutOfStock()) {
			ClientPlayNetworking.send(
				new RegistryTradePayload(this.menu.containerId, part.villager(), part.index(), this.merged, many, Money.price(part.offer()))
			);
		}
	}

	/** 검색 칸에 쓰는 중이거나 Tab으로 다른 버튼에 가 있으면 Space를 가로채지 않는다. */
	private boolean canUseKey() {
		return (this.getFocused() == null || this.getFocused() == this.list) && this.list.selected() != null;
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (GrindsetVillagerClient.TRADE_ALL.matches(event) && this.canUseKey()) {
			if (!this.keyHeld) {
				this.keyHeld = true;
				this.tradeSelected(true);
			}

			return true;
		}

		return super.keyPressed(event);
	}

	@Override
	public boolean keyReleased(final KeyEvent event) {
		if (GrindsetVillagerClient.TRADE_ALL.matches(event)) {
			this.keyHeld = false;
		}

		return super.keyReleased(event);
	}

	/** 26.4 전에는 게임이 마우스 휠을 목록에 전하지 않는다. */
	@Override
	public boolean mouseScrolled(final double x, final double y, final double scrollX, final double scrollY) {
		return this.list.isMouseOver(x, y) && this.list.mouseScrolled(x, y, scrollX, scrollY) || super.mouseScrolled(x, y, scrollX, scrollY);
	}

	@Override
	public boolean mouseClicked(final MouseButtonEvent event, final boolean doubleClick) {
		if (GrindsetVillagerClient.TRADE_ALL.matchesMouse(event) && this.canUseKey()) {
			this.tradeSelected(true);
			return true;
		}

		return super.mouseClicked(event, doubleClick);
	}

	// ---- 그리기 ----

	@Override
	public void extractBackground(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		Panel.extract(graphics, this.leftPos, this.topPos, WIDTH, HEIGHT, this.menu.slots);
		TradeRow row = this.list.selected();
		boolean canTrade = row != null && !row.best().offer().isOutOfStock();
		this.once.active = canTrade;
		this.many.active = canTrade;
	}

	@Override
	protected void extractLabels(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY) {
		graphics.text(this.font, this.title, 8, 6, Panel.TEXT_COLOR, false);
		List<Seller> sellers = this.menu.sellers();
		if (sellers.isEmpty()) {
			graphics.centeredText(this.font, Component.translatable("gui.grindset_villager.registry.empty"), WIDTH / 2, LIST_TOP + 50, Panel.EMPTY_TEXT_COLOR);
		}

		Panel.extractMoney(graphics, this.font, Money.get().total(this.inventory), MONEY_LEFT, RegistryMenu.INVENTORY_TOP);
		Component count = Component.translatable("gui.grindset_villager.registry.members", sellers.size(), RegistryBook.LIMIT);
		graphics.text(this.font, count, MONEY_LEFT, RegistryMenu.INVENTORY_TOP + 60, Panel.TEXT_COLOR, false);
	}
}
