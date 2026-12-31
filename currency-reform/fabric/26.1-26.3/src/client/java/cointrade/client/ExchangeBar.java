package cointrade.client;

import cointrade.Coin;
import cointrade.Exchange;
import cointrade.ExchangePayload;
import cointrade.Purse;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;

/** 거래 화면 위에 붙는 환전 버튼과 아래에 보이는 가진 돈. */
public final class ExchangeBar {
	private static final int HEIGHT = 20;
	private static final int GAP = 2;
	private static final int BACKGROUND_COLOR = 0xD0101010;
	private static final int TEXT_COLOR = 0xFFFFFFFF;
	private static final int HINT_COLOR = 0xFFC0C0C0;
	private final MerchantMenu menu;
	private final Inventory inventory;
	private final Button sell;
	private final Button buy;
	private final Button tidy;

	public ExchangeBar(final MerchantMenu menu, final Inventory inventory) {
		this.menu = menu;
		this.inventory = inventory;
		this.sell = this.button(Exchange.Action.SELL_EMERALDS, "sell_emeralds", 91);
		this.buy = this.button(Exchange.Action.BUY_EMERALDS, "buy_emeralds", 91);
		this.tidy = this.button(Exchange.Action.TIDY_COINS, "tidy_coins", 90);
	}

	private Button button(final Exchange.Action action, final String name, final int width) {
		String key = "gui.currency_reform." + name;
		return Button.builder(
				Component.translatable(key),
				button -> ClientPlayNetworking.send(new ExchangePayload(this.menu.containerId, action.ordinal(), Minecraft.getInstance().hasShiftDown()))
			)
			.size(width, HEIGHT)
			.tooltip(Tooltip.create(Component.translatable(key + ".tooltip", Exchange.EMERALD_VALUE)))
			.build();
	}

	public void addTo(final Consumer<Button> screen) {
		List.of(this.sell, this.buy, this.tidy).forEach(screen);
	}

	public void place(final int left, final int top) {
		int x = left;
		for (Button button : List.of(this.sell, this.buy, this.tidy)) {
			button.setX(x);
			button.setY(top - HEIGHT - GAP);
			x += button.getWidth() + GAP;
		}
	}

	/** 떠돌이 상인은 환전해 주지 않는다. 경험치 막대가 있는지로 주민과 구별한다. */
	public void update() {
		boolean villager = this.menu.showProgressBar();
		this.sell.visible = villager;
		this.buy.visible = villager;
		this.tidy.visible = villager;
		boolean hasEmerald = false;
		for (int slot = 0; slot < this.inventory.getContainerSize(); slot++) {
			hasEmerald |= Exchange.isPlainEmerald(this.inventory.getItem(slot));
		}

		this.sell.active = hasEmerald;
		this.buy.active = Purse.total(this.inventory) >= Exchange.EMERALD_VALUE;
		this.tidy.active = Purse.looseCoins(this.inventory) > 0;
	}

	public void extractMoney(final GuiGraphicsExtractor graphics, final Font font, final int left, final int bottom) {
		long money = Purse.total(this.inventory);
		Component label = Component.translatable("gui.currency_reform.money");
		Component shortcuts = Component.translatable("gui.currency_reform.shortcuts");
		// 창이 낮으면 체력과 핫바 위에 겹치므로 바탕을 깐다
		graphics.fill(left - 3, bottom + 2, left + font.width(shortcuts) + 3, bottom + 32, BACKGROUND_COLOR);
		graphics.text(font, label, left, bottom + 7, TEXT_COLOR);
		int x = left + font.width(label) + 4;
		for (Coin coin : List.of(Coin.GOLD, Coin.SILVER, Coin.COPPER)) {
			String count = Long.toString(coin.countIn(money));
			graphics.fakeItem(coin.stack(1), x, bottom + 3);
			graphics.text(font, count, x + 18, bottom + 7, TEXT_COLOR);
			x += 18 + font.width(count) + 6;
		}

		graphics.text(font, shortcuts, left, bottom + 21, HINT_COLOR);
	}
}
