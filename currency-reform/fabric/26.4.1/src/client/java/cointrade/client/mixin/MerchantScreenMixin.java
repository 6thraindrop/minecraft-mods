package cointrade.client.mixin;

import cointrade.BulkTradePayload;
import cointrade.client.CoinVillageTradeClient;
import cointrade.client.ExchangeBar;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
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

	@Shadow
	private int selectedOfferIndex;
	@Shadow
	private boolean hasSelectedTrade;

	private MerchantScreenMixin(final MerchantMenu menu, final Inventory inventory, final Component title) {
		super(menu, inventory, title);
	}

	/** Shift를 누르고 고르면 끝까지, Ctrl을 누르고 고르면 한 번 거래한다. */
	@Inject(method = "selectTrade", at = @At("HEAD"), cancellable = true)
	private void coinTrade$tradeOnClick(final int index, final CallbackInfo info) {
		boolean many = this.minecraft.hasShiftDown();
		if (many || this.minecraft.hasControlDown()) {
			this.coinTrade$trade(index, many);
			info.cancel();
		}
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void coinTrade$tradeOnKey(final KeyEvent event, final CallbackInfoReturnable<Boolean> info) {
		if (CoinVillageTradeClient.BULK_TRADE.matches(event) && !this.isInputCaptured() && this.coinTrade$canRepeat()) {
			if (!event.repeat()) {
				this.coinTrade$trade(this.selectedOfferIndex, true);
			}

			info.setReturnValue(true);
		}
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void coinTrade$tradeOnMouseKey(final MouseButtonEvent event, final boolean doubleClick, final CallbackInfoReturnable<Boolean> info) {
		if (CoinVillageTradeClient.BULK_TRADE.matchesMouse(event) && this.coinTrade$canRepeat()) {
			this.coinTrade$trade(this.selectedOfferIndex, true);
			info.setReturnValue(true);
		}
	}

	/** Tab으로 다른 버튼에 가 있으면 Space는 바닐라처럼 그 버튼을 누른다. 엉뚱한 거래를 하지 않게 한다. */
	@Unique
	private boolean coinTrade$canRepeat() {
		if (!this.hasSelectedTrade || this.selectedOfferIndex >= this.menu.getOffers().size()) {
			return false;
		}

		ComponentPath focus = this.getCurrentFocusPath();
		return focus == null
			|| focus.leafComponent() instanceof TradeOfferButtonAccessor button
				&& button.coinTrade$offer() == this.menu.getOffers().get(this.selectedOfferIndex);
	}

	@Unique
	private void coinTrade$trade(final int index, final boolean many) {
		this.selectedOfferIndex = index;
		this.hasSelectedTrade = true;
		this.menu.setSelectionHint(index);
		ClientPlayNetworking.send(new BulkTradePayload(this.menu.containerId, index, many));
	}

	/** 바닐라도 거래 목록이 도착했을 때 여기서 목록 버튼을 만든다. */
	@Inject(method = "tradesChanged", at = @At("TAIL"))
	private void coinTrade$addBar(final CallbackInfo info) {
		if (this.coinTrade$bar == null) {
			this.coinTrade$bar = new ExchangeBar(this.menu, this.minecraft.player.getInventory());
			this.coinTrade$bar.addTo(this::addRenderableWidget);
			this.coinTrade$bar.place(this.leftPos, this.topPos);
			this.coinTrade$bar.update();
		}
	}

	@Inject(method = "repositionElements", at = @At("TAIL"))
	private void coinTrade$moveBar(final CallbackInfo info) {
		if (this.coinTrade$bar != null) {
			this.coinTrade$bar.place(this.leftPos, this.topPos);
		}
	}

	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void coinTrade$showMoney(final GuiGraphicsExtractor graphics, final CallbackInfo info) {
		if (this.coinTrade$bar != null) {
			this.coinTrade$bar.update();
			this.coinTrade$bar.extractMoney(graphics, this.font, this.leftPos, this.topPos + this.imageHeight);
		}
	}
}
