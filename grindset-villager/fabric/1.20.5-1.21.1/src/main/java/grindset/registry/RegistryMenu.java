package grindset.registry;

import grindset.Game;
import grindset.Network;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** 등록소 화면. 명단과 거래는 바뀔 때마다 {@link RegistryViewPayload}로 보낸다. */
public class RegistryMenu extends AbstractContainerMenu implements SellerView {
	public static final int INVENTORY_LEFT = 8;
	public static final int INVENTORY_TOP = 149;
	private static final int REACH_BUFFER = 4;
	private static final int REFRESH_INTERVAL = 20;
	private static final int MAIN_SLOTS = 27;
	private final @Nullable Server server;
	private List<Seller> sellers = List.of();
	private Runnable onSellersChanged = () -> {};

	/** 서버에서만 아는 것. */
	private static final class Server {
		private final ServerLevel level;
		private final GlobalPos registry;
		private final Job job;
		private final ServerPlayer player;
		private @Nullable List<Object> sent;
		private int untilRefresh;

		private Server(final ServerLevel level, final BlockPos pos, final Job job, final ServerPlayer player) {
			this.level = level;
			this.registry = GlobalPos.of(level.dimension(), pos);
			this.job = job;
			this.player = player;
		}
	}

	public RegistryMenu(final int containerId, final Inventory inventory) {
		this(containerId, inventory, null);
	}

	public RegistryMenu(final int containerId, final Inventory inventory, final ServerLevel level, final BlockPos pos, final Job job) {
		this(containerId, inventory, new Server(level, pos, job, (ServerPlayer)inventory.player));
	}

	private RegistryMenu(final int containerId, final Inventory inventory, final @Nullable Server server) {
		super(RegistryContent.MENU, containerId);
		this.server = server;
		Game.playerSlots(inventory, INVENTORY_LEFT, INVENTORY_TOP).forEach(this::addSlot);
	}

	@Override
	public List<Seller> sellers() {
		return this.sellers;
	}

	@Override
	public void setSellers(final List<Seller> sellers) {
		this.sellers = sellers;
		this.onSellersChanged.run();
	}

	public void onSellersChanged(final Runnable listener) {
		this.onSellersChanged = listener;
	}

	/** 화면을 연 채 관전 모드가 된 사람은 보기만 한다. */
	private boolean canUse(final ServerPlayer player) {
		return !player.isSpectator() && this.stillValid(player);
	}

	public static void receive(final ServerPlayer player, final RegistryTradePayload payload) {
		if (player.containerMenu instanceof RegistryMenu menu && menu.containerId == payload.containerId()) {
			menu.trade(payload);
		}
	}

	public static void receive(final ServerPlayer player, final RegistryRemovePayload payload) {
		if (player.containerMenu instanceof RegistryMenu menu && menu.containerId == payload.containerId()) {
			menu.removeMember(payload.villager());
		}
	}

	public int trade(final RegistryTradePayload payload) {
		if (this.server == null || !this.canUse(this.server.player)) {
			return 0;
		}

		int traded = RegistryTrade.trade(this.server.level, this.server.registry, this.server.player, payload);
		this.server.untilRefresh = 0;
		return traded;
	}

	public void removeMember(final UUID villager) {
		if (this.server != null && this.canUse(this.server.player)) {
			RegistryBook book = RegistryBook.get(this.server.level.getServer());
			if (this.server.registry.equals(book.homeOf(villager))) {
				book.remove(villager);
				this.server.untilRefresh = 0;
			}
		}
	}

	@Override
	public void broadcastChanges() {
		super.broadcastChanges();
		if (this.server != null && this.server.untilRefresh-- <= 0) {
			this.server.untilRefresh = REFRESH_INTERVAL;
			this.sendSellers(this.server);
		}
	}

	/** 재입고, 다른 사람의 거래, 등록 변화가 있을 때만 다시 보낸다. */
	private void sendSellers(final Server server) {
		this.sellers = RegistryTrade.view(server.level, server.registry, server.player);
		List<Object> state = Seller.fingerprint(this.sellers);
		if (!state.equals(server.sent)) {
			server.sent = state;
			Network.send(server.player, new RegistryViewPayload(this.containerId, this.sellers));
		}
	}

	@Override
	public ItemStack quickMoveStack(final Player player, final int slotIndex) {
		var slot = this.slots.get(slotIndex);
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		boolean moved = slotIndex < MAIN_SLOTS
			? this.moveItemStackTo(stack, MAIN_SLOTS, this.slots.size(), false)
			: this.moveItemStackTo(stack, 0, MAIN_SLOTS, false);
		if (stack.isEmpty()) {
			slot.set(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}

		return moved ? before : ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(final Player player) {
		return this.server == null
			|| Game.level(player) == this.server.level
				&& Game.canReach(player, this.server.registry.pos(), REACH_BUFFER)
				&& this.server.level.getBlockState(this.server.registry.pos()).getBlock() instanceof RegistryBlock block
				&& block.job == this.server.job;
	}
}
