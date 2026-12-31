package grindset.station;

import grindset.Fields;
import grindset.StoredContainer;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** 등록한 주민의 일을 하고 결과를 모으는 27칸짜리 보관함. */
public abstract class StationBlockEntity extends StoredContainer implements Working {
	public static final int SIZE = 27;
	private final Station station;
	private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);

	/** 화면 제목에 보이는 상태. 이름은 언어 파일의 열쇠로도 쓴다. */
	public enum Status {
		WORKING, NEEDS_VILLAGERS, WAITING, FULL, NEEDS_COMPOSTER, NEEDS_FOOD, NEEDS_BED, NOT_READY, SUMMONING, GUARDED, NO_ROOM;

		Component text() {
			return Component.translatable("gui.grindset_villager.station." + this.name().toLowerCase(java.util.Locale.ROOT));
		}
	}

	StationBlockEntity(final Station station, final BlockPos pos, final BlockState state) {
		super(StationContent.BLOCK_ENTITIES.get(station), pos, state);
		this.station = station;
	}

	final List<Villager> residents(final ServerLevel level) {
		return this.station.residents(level, this.worldPosition);
	}

	/** 넣을 수 있는 만큼 넣고, {@code stack}에는 남은 것만 둔다. */
	final void insert(final ItemStack stack) {
		insert(this.items, stack);
		this.setChanged();
	}

	/** 모두 들어갈 때만 넣는다. */
	final boolean insertAll(final List<ItemStack> stacks) {
		NonNullList<ItemStack> after = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		for (int slot = 0; slot < SIZE; slot++) {
			after.set(slot, this.items.get(slot).copy());
		}

		for (ItemStack stack : stacks) {
			ItemStack left = stack.copy();
			insert(after, left);
			if (!left.isEmpty()) {
				return false;
			}
		}

		for (int slot = 0; slot < SIZE; slot++) {
			this.items.set(slot, after.get(slot));
		}

		this.setChanged();
		return true;
	}

	private static void insert(final List<ItemStack> slots, final ItemStack stack) {
		for (ItemStack slot : slots) {
			if (!slot.isEmpty() && ItemStack.isSameItemSameTags(slot, stack)) {
				int moved = Mth.clamp(slot.getMaxStackSize() - slot.getCount(), 0, stack.getCount());
				slot.grow(moved);
				stack.shrink(moved);
			}
		}

		for (int i = 0; i < slots.size() && !stack.isEmpty(); i++) {
			if (slots.get(i).isEmpty()) {
				slots.set(i, stack.split(stack.getMaxStackSize()));
			}
		}
	}

	// ---- 칸 ----

	@Override
	public int getContainerSize() {
		return SIZE;
	}

	@Override
	protected NonNullList<ItemStack> getItems() {
		return this.items;
	}

	@Override
	protected void setItems(final NonNullList<ItemStack> items) {
		this.items = items;
	}

	/** 깔때기로 넣을 수 있는 것. */
	@Override
	public abstract boolean canPlaceItem(int slot, ItemStack stack);

	/** 깔때기로 뺄 수 있는 것. */
	@Override
	public boolean canTakeItem(final Container into, final int slot, final ItemStack stack) {
		return true;
	}

	// ---- 저장과 화면 ----

	@Override
	protected void read(final Fields input) {
		this.items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		input.readItems(this.items);
	}

	@Override
	protected void write(final Fields output) {
		output.writeItems(this.items);
	}

	@Override
	protected Component getDefaultName() {
		return this.getBlockState().getBlock().getName();
	}

	@Override
	public Component getDisplayName() {
		if (!(this.level instanceof ServerLevel server)) {
			return super.getDisplayName();
		}

		return ((StationBlock)this.getBlockState().getBlock()).title(server, this.worldPosition, this.getName(), this.status(server));
	}

	@Override
	protected AbstractContainerMenu createMenu(final int containerId, final Inventory inventory) {
		return ChestMenu.threeRows(containerId, inventory, this);
	}
}
