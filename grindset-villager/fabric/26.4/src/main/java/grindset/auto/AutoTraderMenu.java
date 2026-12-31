package grindset.auto;

import grindset.Game;
import grindset.money.Money;
import grindset.registry.RegistryMenu;
import grindset.registry.RegistryTrade;
import grindset.registry.RegistryViewPayload;
import grindset.registry.Seller;
import grindset.registry.SellerView;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import org.jspecify.annotations.Nullable;

/** 자동 거래기 화면. 거래를 고르고, 재료를 넣고, 결과와 돈을 꺼낸다. */
public class AutoTraderMenu extends AbstractContainerMenu implements SellerView {
	public static final int WITHDRAW_ALL = 100;
	public static final int NEXT_REGISTRY = 101;
	public static final int CLEAR_TRADE = 102;
	public static final int SLOT_TOP = 96;
	public static final int INPUT_LEFT = 8;
	public static final int OUTPUT_LEFT = 80;
	public static final int MONEY_SLOT_LEFT = 150;
	private static final int STACK = 64;
	private static final int REFRESH_INTERVAL = 20;
	private static final int INVENTORY_START = AutoTraderBlockEntity.MONEY_IN + 1;
	private static final int HOTBAR_START = INVENTORY_START + 27;
	private static final AutoTraderViewPayload EMPTY_VIEW = new AutoTraderViewPayload(0, 0, 0, Status.NOT_READY, Optional.empty(), 0);
	private final @Nullable AutoTraderBlockEntity trader;
	private final Container container;
	private final Player player;
	private List<Seller> sellers = List.of();
	private AutoTraderViewPayload view = EMPTY_VIEW;
	private Runnable onChanged = () -> {};
	private @Nullable List<Object> sentSellers;
	private @Nullable List<Object> sentView;
	private int untilRefresh;

	public AutoTraderMenu(final int containerId, final Inventory inventory) {
		this(containerId, inventory, null, new SimpleContainer(AutoTraderBlockEntity.SIZE));
	}

	AutoTraderMenu(final int containerId, final Inventory inventory, final AutoTraderBlockEntity trader) {
		this(containerId, inventory, trader, trader);
	}

	private AutoTraderMenu(final int containerId, final Inventory inventory, final @Nullable AutoTraderBlockEntity trader, final Container container) {
		super(AutoTraderContent.MENU, containerId);
		this.trader = trader;
		this.container = container;
		this.player = inventory.player;
		for (int i = 0; i < AutoTraderBlockEntity.INPUTS; i++) {
			this.addSlot(new Game.WorkSlot(container, i, INPUT_LEFT + i * 18, SLOT_TOP, false) {
				@Override
				public boolean mayPlace(final ItemStack stack) {
					return AutoTraderBlockEntity.needs(AutoTraderMenu.this.trade(), stack);
				}
			});
		}

		for (int i = 0; i < AutoTraderBlockEntity.OUTPUTS; i++) {
			this.addSlot(new Game.WorkSlot(container, AutoTraderBlockEntity.INPUTS + i, OUTPUT_LEFT + i * 18, SLOT_TOP, true) {
				@Override
				public boolean mayPlace(final ItemStack stack) {
					return false;
				}

				@Override
				public void onTake(final Player taker, final ItemStack taken) {
					super.onTake(taker, taken);
					if (AutoTraderMenu.this.trader != null && taker instanceof ServerPlayer serverPlayer) {
						AutoTraderMenu.this.trader.giveXp(serverPlayer);
					}
				}
			});
		}

		this.addSlot(new Game.WorkSlot(container, AutoTraderBlockEntity.MONEY_IN, MONEY_SLOT_LEFT, SLOT_TOP, false) {
			@Override
			public boolean mayPlace(final ItemStack stack) {
				return Money.get().isMoney(stack);
			}
		});
		this.addStandardInventorySlots(inventory, RegistryMenu.INVENTORY_LEFT, RegistryMenu.INVENTORY_TOP);
	}

	/** 지금 고른 거래. 클라이언트는 서버가 알려 준 것을 쓴다. */
	private @Nullable MerchantOffer trade() {
		return this.trader != null ? this.trader.trade() : this.view.trade().orElse(null);
	}

	@Override
	public List<Seller> sellers() {
		return this.sellers;
	}

	@Override
	public void setSellers(final List<Seller> sellers) {
		this.sellers = sellers;
		this.onChanged.run();
	}

	public AutoTraderViewPayload view() {
		return this.view;
	}

	public void setView(final AutoTraderViewPayload view) {
		this.view = view;
		this.onChanged.run();
	}

	public void onChanged(final Runnable listener) {
		this.onChanged = listener;
	}

	public void select(final ServerPlayer player, final AutoTraderSelectPayload payload) {
		if (this.trader == null || player.isSpectator() || !this.stillValid(player)) {
			return;
		}

		for (Seller seller : this.sellers) {
			if (seller.id().equals(payload.villager()) && payload.offer() >= 0 && payload.offer() < seller.offers().size()) {
				this.trader.select(seller.offers().get(payload.offer()));
			}
		}
	}

	@Override
	public boolean clickMenuButton(final Player clicker, final int buttonId) {
		if (this.trader == null || !(clicker instanceof ServerPlayer serverPlayer)) {
			return false;
		}

		switch (buttonId) {
			case WITHDRAW_ALL -> {
				for (Money.Unit unit : Money.get().units()) {
					this.trader.withdraw(serverPlayer, unit, Long.MAX_VALUE);
				}
			}
			case NEXT_REGISTRY -> {
				this.trader.useNextRegistry();
				this.untilRefresh = 0;
			}
			case CLEAR_TRADE -> this.trader.select(null);
			default -> {
				if (buttonId < 0 || buttonId >= Money.get().units().size() * 2) {
					return false;
				}

				this.trader.withdraw(serverPlayer, Money.get().units().get(buttonId / 2), buttonId % 2 == 1 ? STACK : 1);
			}
		}

		return true;
	}

	/** {@code unit}은 {@link Money#units}에서 몇 번째인지다. */
	public static int withdrawButton(final int unit, final boolean wholeStack) {
		return unit * 2 + (wholeStack ? 1 : 0);
	}

	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (this.trader != null && this.player instanceof ServerPlayer serverPlayer) {
			if (this.untilRefresh-- <= 0) {
				this.untilRefresh = REFRESH_INTERVAL;
				this.sendSellers(serverPlayer, this.trader);
			}

			this.sendView(serverPlayer, this.trader);
		}
	}

	/** 자동 거래에는 할인이 없으므로 누가 보든 원래 값을 보여 준다. */
	private void sendSellers(final ServerPlayer viewer, final AutoTraderBlockEntity from) {
		GlobalPos registry = from.registry();
		this.sellers = registry == null ? List.of() : RegistryTrade.view(viewer.level(), registry, null);
		List<Object> state = Seller.fingerprint(this.sellers);
		if (!state.equals(this.sentSellers)) {
			this.sentSellers = state;
			ServerPlayNetworking.send(viewer, new RegistryViewPayload(this.containerId, this.sellers));
		}
	}

	private void sendView(final ServerPlayer viewer, final AutoTraderBlockEntity from) {
		MerchantOffer trade = from.trade();
		this.view = new AutoTraderViewPayload(
			this.containerId, from.balance(), from.xp(), from.status(), Optional.ofNullable(trade).map(MerchantOffer::copy), from.registrySides().size()
		);
		// 거래는 고르거나 값이 바뀔 때마다 새 객체가 된다
		List<Object> state = List.of(this.view.balance(), this.view.xp(), this.view.status(), System.identityHashCode(trade), this.view.registries());
		if (!state.equals(this.sentView)) {
			this.sentView = state;
			ServerPlayNetworking.send(viewer, this.view);
		}
	}

	@Override
	public ItemStack quickMoveStack(final Player mover, final int slotIndex) {
		Slot slot = this.slots.get(slotIndex);
		ItemStack stack = slot.getItem();
		if (stack.isEmpty()) {
			return ItemStack.EMPTY;
		}

		ItemStack before = stack.copy();
		boolean moved;
		if (slotIndex < INVENTORY_START) {
			moved = this.moveItemStackTo(stack, INVENTORY_START, this.slots.size(), true);
		} else if (Money.get().isMoney(stack)) {
			moved = this.moveItemStackTo(stack, AutoTraderBlockEntity.MONEY_IN, INVENTORY_START, false);
		} else if (AutoTraderBlockEntity.needs(this.trade(), stack)) {
			moved = this.moveItemStackTo(stack, 0, AutoTraderBlockEntity.INPUTS, false);
		} else {
			moved = slotIndex < HOTBAR_START
				? this.moveItemStackTo(stack, HOTBAR_START, this.slots.size(), false)
				: this.moveItemStackTo(stack, INVENTORY_START, HOTBAR_START, false);
		}

		if (!moved) {
			return ItemStack.EMPTY;
		}

		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}

		slot.onTake(mover, before);
		return before;
	}

	@Override
	public boolean stillValid(final Player viewer) {
		return this.container.stillValid(viewer);
	}
}
