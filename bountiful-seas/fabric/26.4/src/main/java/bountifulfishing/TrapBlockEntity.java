package bountifulfishing;

import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** 통발. 미끼가 있고 둘레에 물이 넉넉하면 5~10분마다 미끼 하나를 쓰고 하나를 잡는다. */
public class TrapBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
	public static final int BAIT = 0;
	public static final int CATCHES = 6;
	public static final int SIZE = 1 + CATCHES;
	public static final int MIN_WAIT = 5 * 60 * 20;
	public static final int MAX_WAIT = 10 * 60 * 20;
	private static final int CHECK_INTERVAL = 20;
	private static final int[] BAIT_SLOTS = {BAIT};
	private static final int[] CATCH_SLOTS = IntStream.range(1, SIZE).toArray();

	/** 통발이 지금 하는 일, 또는 멈춘 까닭. */
	public enum Status {
		WAITING, NO_BAIT, LITTLE_WATER, NOTHING_LIVES_HERE, FULL
	}

	private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	private int wait;
	private int untilCheck;
	private Status status = Status.NO_BAIT;

	public TrapBlockEntity(final BlockPos pos, final BlockState state) {
		super(TrapContent.BLOCK_ENTITY, pos, state);
	}

	public Status status() {
		return this.status;
	}

	public void tick(final ServerLevel level) {
		if (--this.untilCheck > 0) {
			return;
		}
		this.untilCheck = CHECK_INTERVAL;
		List<Fish> candidates = this.candidates(level);
		if (this.status != Status.WAITING) {
			return;
		}
		if (this.wait <= 0) {
			this.wait = level.getRandom().nextIntBetweenInclusive(MIN_WAIT, MAX_WAIT);
		}
		this.wait -= CHECK_INTERVAL;
		if (this.wait <= 0) {
			this.items.get(BAIT).shrink(1);
			this.store(new ItemStack(Fish.pick(candidates, level.getRandom()).item()));
		}
		this.setChanged();
	}

	/** 지금 상태를 고치고, 잡을 수 있으면 여기 살면서 넣을 자리도 있는 것을 돌려준다. */
	private List<Fish> candidates(final ServerLevel level) {
		if (this.items.get(BAIT).isEmpty()) {
			this.status = Status.NO_BAIT;
			return List.of();
		}
		if (!level.getFluidState(this.worldPosition).is(FluidTags.WATER) || !Shoal.hasEnoughWater(level, this.worldPosition)) {
			this.status = Status.LITTLE_WATER;
			return List.of();
		}
		List<Fish> locals = Terrain.at(level, this.worldPosition).map(terrain -> Fish.in(terrain, Fish.Method.TRAP)).orElse(List.of());
		List<Fish> fitting = locals.stream().filter(fish -> this.slotFor(new ItemStack(fish.item())) >= 0).toList();
		this.status = locals.isEmpty() ? Status.NOTHING_LIVES_HERE : fitting.isEmpty() ? Status.FULL : Status.WAITING;
		return fitting;
	}

	/** 하나를 더 넣을 수 있는 칸. 같은 것이 있는 칸을 먼저 고르고, 없으면 -1이다. */
	private int slotFor(final ItemStack stack) {
		int empty = -1;
		for (int slot : CATCH_SLOTS) {
			ItemStack held = this.items.get(slot);
			if (held.isEmpty()) {
				empty = empty < 0 ? slot : empty;
			} else if (ItemStack.isSameItemSameComponents(held, stack) && held.getCount() < held.getMaxStackSize()) {
				return slot;
			}
		}
		return empty;
	}

	private void store(final ItemStack stack) {
		int slot = this.slotFor(stack);
		if (this.items.get(slot).isEmpty()) {
			this.items.set(slot, stack);
		} else {
			this.items.get(slot).grow(1);
		}
	}

	@Override
	public boolean canPlaceItem(final int slot, final ItemStack stack) {
		return slot == BAIT && Bait.of(stack) != null;
	}

	/** 깔때기는 위와 옆에서 미끼를 넣고, 아래로 잡은 것을 뺀다. */
	@Override
	public int[] getSlotsForFace(final Direction side) {
		return side == Direction.DOWN ? CATCH_SLOTS : BAIT_SLOTS;
	}

	@Override
	public boolean canPlaceItemThroughFace(final int slot, final ItemStack stack, final @Nullable Direction side) {
		return this.canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(final int slot, final ItemStack stack, final Direction side) {
		return slot != BAIT;
	}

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

	@Override
	protected Component getDefaultName() {
		return TrapContent.BLOCK.getName();
	}

	@Override
	protected AbstractContainerMenu createMenu(final int containerId, final Inventory inventory) {
		return new TrapMenu(containerId, inventory, this);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, this.items);
		this.wait = input.getIntOr("Wait", 0);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
		output.putInt("Wait", this.wait);
	}
}
