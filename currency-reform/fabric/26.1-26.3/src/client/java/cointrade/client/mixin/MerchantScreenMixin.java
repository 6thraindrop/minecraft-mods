package cointrade.client.mixin;

import cointrade.BulkTradePayload;
import cointrade.client.CoinVillageTradeClient;
import cointrade.client.ExchangeBar;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MerchantMenu;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MerchantScreen.class)
abstract class MerchantScreenMixin extends AbstractContainerScreen<MerchantMenu> {
	@Unique
	private @Nullable ExchangeBar coinTrade$bar;

	/** 키를 누르고 있으면 같은 이벤트가 되풀이해서 온다. */
	@Unique
	private boolean coinTrade$held;

	/** 거래를 고른 적이 있는지. 바닐라는 고르기 전에도 첫 번째를 고른 것으로 친다. */
	@Unique
	private boolean coinTrade$chosen;

	@Shadow
	private int shopItem;
	@Shadow
	int scrollOff;

	private MerchantScreenMixin(final MerchantMenu menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title);
	}

	/** Shift를 누르고 고르면 끝까지, Ctrl을 누르고 고르면 한 번 거래한다. */
	@Inject(method = "postButtonClick", at = @At("HEAD"), cancellable = true)
	private void coinTrade$tradeOnClick(final CallbackInfo info) {
		this.coinTrade$chosen = true;
		boolean many = this.minecraft.hasShiftDown();
		if (many || this.minecraft.hasControlDown()) {
			this.coinTrade$trade(this.shopItem, many);
			info.cancel();
		}
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		if (CoinVillageTradeClient.BULK_TRADE.matches(event) && this.coinTrade$canRepeat()) {
			if (!this.coinTrade$held) {
				this.coinTrade$held = true;
				this.coinTrade$trade(this.shopItem, true);
			}

			return true;
		}

		return super.keyPressed(event);
	}

	@Override
	public boolean keyReleased(final KeyEvent event) {
		if (CoinVillageTradeClient.BULK_TRADE.matches(event)) {
			this.coinTrade$held = false;
		}

		return super.keyReleased(event);
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void coinTrade$tradeOnMouseKey(final MouseButtonEvent event, final boolean doubleClick, final CallbackInfoReturnable<Boolean> info) {
		if (CoinVillageTradeClient.BULK_TRADE.matchesMouse(event) && this.coinTrade$canRepeat()) {
			this.coinTrade$trade(this.shopItem, true);
			info.setReturnValue(true);
		}
	}

	/** Tab으로 다른 버튼에 가 있으면 Space는 바닐라처럼 그 버튼을 누른다. 엉뚱한 거래를 하지 않게 한다. */
	@Unique
	private boolean coinTrade$canRepeat() {
		if (!this.coinTrade$chosen || this.shopItem >= this.menu.getOffers().size()) {
			return false;
		}

		GuiEventListener focus = this.getFocused();
		return focus == null || focus instanceof TradeOfferButtonAccessor button && button.coinTrade$index() + this.scrollOff == this.shopItem;
	}

	@Unique
	private void coinTrade$trade(final int index, final boolean many) {
		this.menu.setSelectionHint(index);
		ClientPlayNetworking.send(new BulkTradePayload(this.menu.containerId, index, many));
	}

	/** 창의 크기를 바꿔도 여기서 버튼을 다시 만든다. */
	@Inject(method = "init", at = @At("TAIL"))
	private void coinTrade$addBar(final CallbackInfo info) {
		this.coinTrade$bar = new ExchangeBar(this.menu, this.minecraft.player.getInventory());
		this.coinTrade$bar.addTo(this::addRenderableWidget);
		this.coinTrade$bar.place(this.leftPos, this.topPos);
		this.coinTrade$bar.update();
	}

	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void coinTrade$showMoney(final GuiGraphicsExtractor graphics, final int mouseX, final int mouseY, final float partialTick, final CallbackInfo info) {
		if (this.coinTrade$bar != null) {
			this.coinTrade$bar.update();
			this.coinTrade$bar.extractMoney(graphics, this.font, this.leftPos, this.topPos + this.imageHeight);
		}
	}
}
