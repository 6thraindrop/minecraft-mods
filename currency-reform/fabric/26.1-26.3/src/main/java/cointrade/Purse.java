package cointrade;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** 플레이어가 가진 돈. 지갑에 든 것과 인벤토리에 낱개로 있는 동전을 함께 다룬다. 금액은 동화 개수다. */
public final class Purse {
	/** 메뉴에 보이는 칸이 아니라서 바뀌어도 자동으로 전해지지 않는다. */
	private static final int OFFHAND_SLOT = 40;

	private Purse() {
	}

	public static long total(final Inventory inventory) {
		return walletBalance(inventory) + looseCoins(inventory);
	}

	public static boolean hasWallet(final Inventory inventory) {
		return findWallet(inventory) >= 0;
	}

	public static long balance(final ItemStack wallet) {
		return wallet.getOrDefault(CoinVillageTrade.BALANCE, 0L);
	}

	public static long walletBalance(final Inventory inventory) {
		long sum = 0;
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			sum += balance(inventory.getItem(slot));
		}

		return sum;
	}

	public static long looseCoins(final Inventory inventory) {
		long sum = 0;
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			sum += value(inventory.getItem(slot));
		}

		return sum;
	}

	/** 동전 묶음을 지갑에 모두 넣는다. 동전이 아니거나 지갑이 없으면 아무 일도 하지 않는다. */
	public static boolean deposit(final Inventory inventory, final ItemStack coins) {
		long value = value(coins);
		if (value == 0 || !addToWallet(inventory, value)) {
			return false;
		}

		coins.setCount(0);
		return true;
	}

	/** 지갑 하나에 직접 넣는다. */
	public static boolean depositInto(final ItemStack wallet, final ItemStack coins) {
		long value = value(coins);
		if (value == 0) {
			return false;
		}

		wallet.set(CoinVillageTrade.BALANCE, balance(wallet) + value);
		coins.setCount(0);
		return true;
	}

	/** 지갑이 있으면 지갑에, 없으면 큰 동전부터 인벤토리에 준다. */
	public static void give(final Inventory inventory, final long money) {
		if (money <= 0 || addToWallet(inventory, money)) {
			return;
		}

		for (ItemStack stack : coins(money)) {
			insert(inventory, stack);
			if (!stack.isEmpty()) {
				Game.drop(inventory.player, stack);
			}
		}
	}

	/** 들어가는 만큼 넣고 나머지를 {@code stack}에 남긴다. 크리에이티브에서는 게임이 들어가지 않은 것을 없애므로 다 들어갈 때만 넣는다. */
	private static void insert(final Inventory inventory, final ItemStack stack) {
		if (!inventory.player.getAbilities().instabuild || Room.fits(inventory, List.of(stack))) {
			inventory.add(-1, stack);
		}
	}

	/** 이만큼 받아도 바닥에 떨어지지 않는지. */
	public static boolean hasRoomFor(final Inventory inventory, final long money) {
		return hasWallet(inventory) || Room.fits(inventory, coins(money));
	}

	/** 큰 동전부터 채운 동전 묶음. */
	public static List<ItemStack> coins(final long money) {
		List<ItemStack> stacks = new ArrayList<>();
		for (Coin coin : List.of(Coin.GOLD, Coin.SILVER, Coin.COPPER)) {
			long left = coin.countIn(money);
			while (left > 0) {
				ItemStack stack = coin.stack((int)Math.min(left, coin.item().getDefaultMaxStackSize()));
				left -= stack.getCount();
				stacks.add(stack);
			}
		}

		return stacks;
	}

	/** 돈을 낸다. 지갑, 작은 동전, 큰 동전 순서로 쓰고 거스름돈을 돌려준다. 돈이나 거스름돈을 받을 자리가 모자라면 아무것도 빼지 않는다. */
	public static boolean take(final Inventory inventory, final long money) {
		if (money < 0 || total(inventory) < money) {
			return false;
		}

		List<ItemStack> before = snapshot(inventory);
		long left = money - takeFromWallets(inventory, money);
		for (Coin coin : Coin.values()) {
			for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
				ItemStack stack = inventory.getItem(slot);
				if (Coin.of(stack) == coin) {
					int used = (int)Math.min(stack.getCount(), Math.ceilDiv(left, coin.value));
					stack.shrink(used);
					left -= (long)used * coin.value;
					changed(inventory, slot);
				}
			}
		}

		if (!hasRoomFor(inventory, -left)) {
			restore(inventory, before);
			return false;
		}

		give(inventory, -left);
		return true;
	}

	/** 모든 칸의 복사본. 바꾸다가 자리가 모자라면 {@link #restore}로 되돌린다. */
	static List<ItemStack> snapshot(final Inventory inventory) {
		List<ItemStack> before = new ArrayList<>();
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			before.add(inventory.getItem(slot).copy());
		}

		return before;
	}

	static void restore(final Inventory inventory, final List<ItemStack> before) {
		for (int slot = 0; slot < before.size(); slot++) {
			inventory.setItem(slot, before.get(slot));
			changed(inventory, slot);
		}
	}

	/** 지갑에서만 최대 {@code money}만큼 빼고, 실제로 뺀 금액을 돌려준다. */
	public static long takeFromWallets(final Inventory inventory, final long money) {
		long left = money;
		for (int slot = 0; slot < inventory.getContainerSize() && left > 0; slot++) {
			ItemStack stack = inventory.getItem(slot);
			long used = Math.min(balance(stack), left);
			if (used > 0) {
				stack.set(CoinVillageTrade.BALANCE, balance(stack) - used);
				left -= used;
				changed(inventory, slot);
			}
		}

		return money - left;
	}

	/** 지갑의 돈을 동전 아이템으로 꺼낸다. 인벤토리에 들어가지 않는 만큼은 지갑에 남는다. */
	public static void withdraw(final Inventory inventory, final Coin coin, final int count) {
		int available = (int)Math.min(count, walletBalance(inventory) / coin.value);
		if (available > 0) {
			ItemStack stack = coin.stack(available);
			insert(inventory, stack);
			takeFromWallets(inventory, (long)(available - stack.getCount()) * coin.value);
		}
	}

	/** 낱개 동전을 지갑에 모으거나, 지갑이 없으면 가장 적은 개수의 동전으로 바꾼다. 바꾼 동전을 놓을 자리가 모자라면 그대로 둔다. */
	public static boolean tidy(final Inventory inventory) {
		List<ItemStack> before = snapshot(inventory);
		long sum = 0;
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			ItemStack stack = inventory.getItem(slot);
			long value = value(stack);
			if (value > 0) {
				sum += value;
				inventory.setItem(slot, ItemStack.EMPTY);
				changed(inventory, slot);
			}
		}

		if (!hasRoomFor(inventory, sum)) {
			restore(inventory, before);
			return false;
		}

		give(inventory, sum);
		return sum > 0;
	}

	/** 동전 묶음의 값. 동전이 아니면 0이다. */
	public static long value(final ItemStack stack) {
		Coin coin = Coin.of(stack);
		return coin == null ? 0 : (long)coin.value * stack.getCount();
	}

	private static int findWallet(final Inventory inventory) {
		for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
			if (inventory.getItem(slot).is(CoinVillageTrade.WALLET)) {
				return slot;
			}
		}

		return -1;
	}

	private static boolean addToWallet(final Inventory inventory, final long money) {
		int slot = findWallet(inventory);
		if (slot < 0) {
			return false;
		}

		ItemStack wallet = inventory.getItem(slot);
		wallet.set(CoinVillageTrade.BALANCE, balance(wallet) + money);
		changed(inventory, slot);
		return true;
	}

	static void changed(final Inventory inventory, final int slot) {
		inventory.setChanged();
		if (slot == OFFHAND_SLOT && inventory.player instanceof ServerPlayer player && player.connection != null) {
			player.connection.send(inventory.createInventoryUpdatePacket(slot));
		}
	}
}
