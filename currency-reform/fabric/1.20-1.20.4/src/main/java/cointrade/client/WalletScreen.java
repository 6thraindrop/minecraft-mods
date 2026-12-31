package cointrade.client;

import cointrade.Coin;
import cointrade.Purse;
import cointrade.WalletMenu;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class WalletScreen extends AbstractContainerScreen<WalletMenu> {
	/** 1.20.2부터는 게임이 화면을 열 때 뒤를 스스로 어둡게 한다. */
	private static final boolean DARKENS_ITSELF = Stream.of(Screen.class.getMethods())
		.noneMatch(method -> method.getParameterCount() == 1 && (method.getName().equals("method_25420") || method.getName().equals("renderBackground")));
	private static final ResourceLocation CHEST_BACKGROUND = ResourceLocation.tryParse("textures/gui/container/generic_54.png");
	private static final int TOP_HEIGHT = 71;
	private static final int PANEL_COLOR = 0xFFC6C6C6;
	private static final int TEXT_COLOR = 0xFF404040;
	private static final int ROWS_TOP = 18;
	private static final int ROW_HEIGHT = 18;
	private final Inventory inventory;
	private final List<WithdrawButton> withdrawButtons = new ArrayList<>();
	private Button depositButton;

	private record WithdrawButton(Coin coin, Button button) {
	}

	public WalletScreen(final WalletMenu menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title);
		this.imageHeight = 168;
		this.inventoryLabelY = this.imageHeight - 94;
		this.inventory = inventory;
	}

	@Override
	protected void init() {
		super.init();
		this.withdrawButtons.clear();
		for (Coin coin : Coin.values()) {
			int y = this.topPos + this.rowTop(coin);
			this.addWithdrawButton(coin, false, this.leftPos + 100, y, 26);
			this.addWithdrawButton(coin, true, this.leftPos + 128, y, 40);
		}

		this.depositButton = this.addRenderableWidget(
			Button.builder(Component.translatable("gui.currency_reform.deposit_all"), button -> this.press(WalletMenu.DEPOSIT_ALL))
				.bounds(this.leftPos + 100, this.topPos + 3, 68, 13)
				.build()
		);
	}

	private void addWithdrawButton(final Coin coin, final boolean wholeStack, final int x, final int y, final int width) {
		Component label = Component.translatable("gui.currency_reform.withdraw", wholeStack ? WalletMenu.STACK : 1);
		Button button = Button.builder(label, pressed -> this.press(WalletMenu.withdrawButton(coin, wholeStack))).bounds(x, y, width, 16).build();
		this.withdrawButtons.add(new WithdrawButton(coin, this.addRenderableWidget(button)));
	}

	private void press(final int buttonId) {
		this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, buttonId);
	}

	/** 비싼 동전이 위로 온다. */
	private int rowTop(final Coin coin) {
		return ROWS_TOP + (Coin.values().length - 1 - coin.ordinal()) * ROW_HEIGHT;
	}

	@Override
	public void render(final GuiGraphics graphics, final int mouseX, final int mouseY, final float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		this.renderTooltip(graphics, mouseX, mouseY);
	}

	@Override
	protected void renderBg(final GuiGraphics graphics, final float partialTick, final int mouseX, final int mouseY) {
		if (!DARKENS_ITSELF) {
			this.renderBackground(graphics);
		}

		Draw.image(graphics, CHEST_BACKGROUND, this.leftPos, this.topPos, 0.0F, 0.0F, this.imageWidth, TOP_HEIGHT);
		Draw.image(graphics, CHEST_BACKGROUND, this.leftPos, this.topPos + TOP_HEIGHT, 0.0F, 126.0F, this.imageWidth, 96);
		graphics.fill(this.leftPos + 7, this.topPos + 17, this.leftPos + 169, this.topPos + TOP_HEIGHT, PANEL_COLOR);

		long balance = Purse.walletBalance(this.inventory);
		this.withdrawButtons.forEach(entry -> entry.button().active = balance >= entry.coin().value);
		this.depositButton.active = Purse.looseCoins(this.inventory) > 0;
	}

	@Override
	protected void renderLabels(final GuiGraphics graphics, final int mouseX, final int mouseY) {
		super.renderLabels(graphics, mouseX, mouseY);
		long balance = Purse.walletBalance(this.inventory);
		for (Coin coin : Coin.values()) {
			int y = this.rowTop(coin);
			graphics.renderFakeItem(coin.stack(1), 10, y);
			Draw.text(graphics, this.font, Component.translatable("gui.currency_reform.count", coin.countIn(balance)), 30, y + 4, TEXT_COLOR, false);
		}
	}
}
