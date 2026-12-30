package bountifulcrops.cooking;

import bountifulcrops.cooking.MachineBlockEntity.View;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** 화면이 있는 도구의 재료, 결과, 연료 칸과 버튼. */
public class MachineMenu extends AbstractContainerMenu {
	public static final int START = 0;
	public static final int PIN = 1;
	public static final int INPUTS = MachineBlockEntity.INPUTS;
	private static final int INVENTORY_TOP = 96;
	private static final int INVENTORY_START = MachineBlockEntity.SIZE;
	private static final int HOTBAR_START = INVENTORY_START + 27;
	private static final int INPUT_LEFT = 30;
	private static final int INPUT_TOP = 18;
	private static final int IN_ROW = 3;
	public final Tool tool;
	private final Container container;
	private final ContainerData data;
	private final Level level;

	MachineMenu(final Tool tool, final int containerId, final Inventory inventory) {
		this(tool, containerId, inventory, new SimpleContainer(MachineBlockEntity.SIZE), new SimpleContainerData(View.COUNT));
	}

	MachineMenu(final Tool tool, final int containerId, final Inventory inventory, final Container container, final ContainerData data) {
		super(BountifulCooking.MENUS.get(tool), containerId);
		this.tool = tool;
		this.container = container;
		this.data = data;
		this.level = Game.level(inventory.player);
		for (int i = 0; i < MachineBlockEntity.INPUTS; i++) {
			int row = i / IN_ROW;
			this.addSlot(new FilledSlot(i, INPUT_LEFT + i % IN_ROW * 18 + row * 9, INPUT_TOP + row * 18));
		}
		this.addSlot(new EmptiedSlot(MachineBlockEntity.RESULT, 121, 27));
		for (int i = 0; i < MachineBlockEntity.LEFTOVER_COUNT; i++) {
			this.addSlot(new EmptiedSlot(MachineBlockEntity.LEFTOVERS + i, 152, 18 + i * 18));
		}
		this.addSlot(new FilledSlot(MachineBlockEntity.FUEL, 8, 36) {
			@Override
			public boolean isActive() {
				return tool.hasFuelSlot();
			}
		});
		for (int i = 0; i < 27; i++) {
			this.addSlot(new Slot(inventory, 9 + i, 8 + i % 9 * 18, INVENTORY_TOP + i / 9 * 18));
		}
		for (int i = 0; i < 9; i++) {
			this.addSlot(new Slot(inventory, i, 8 + i * 18, INVENTORY_TOP + 58));
		}
		this.addDataSlots(data);
	}

	private class FilledSlot extends Slot {
		FilledSlot(final int slot, final int x, final int y) {
			super(MachineMenu.this.container, slot, x, y);
		}

		/** 클라이언트는 고정한 재료를 정확히 모르므로 서버가 다시 확인한다. */
		@Override
		public boolean mayPlace(final ItemStack stack) {
			return MachineMenu.this.accepts(this.getContainerSlot(), stack);
		}
	}

	private class EmptiedSlot extends Slot {
		EmptiedSlot(final int slot, final int x, final int y) {
			super(MachineMenu.this.container, slot, x, y);
		}

		@Override
		public boolean mayPlace(final ItemStack stack) {
			return false;
		}
	}

	private boolean accepts(final int slot, final ItemStack stack) {
		return this.container instanceof MachineBlockEntity machine
			? machine.canPlaceItem(slot, stack)
			: slot == MachineBlockEntity.FUEL ? MachineBlockEntity.isFuel(this.level, this.tool, stack) : MachineBlockEntity.isIngredient(this.tool, stack);
	}

	private int get(final View view) {
		return this.data.get(view.ordinal());
	}

	/** 진행 정도, 0~1. */
	public float progress() {
		return part(this.get(View.PROGRESS), this.get(View.TOTAL));
	}

	/** 지금 타는 연료나 부은 기름이 남은 정도, 0~1. */
	public float fuelLeft() {
		return part(this.get(View.BURNING), this.get(View.BURN_TOTAL));
	}

	/** 부은 기름으로 더 튀길 수 있는 횟수. */
	public int friesLeft() {
		return this.get(View.BURNING);
	}

	/** 튀길 기름이 있거나 새로 부을 수 있는지. */
	public boolean isOiled() {
		return this.get(View.OILED) != 0;
	}

	/** 폐식용유가 남아 새 기름을 붓지 못하는지. */
	public boolean hasUsedOil() {
		return this.slots.subList(MachineBlockEntity.LEFTOVERS, MachineBlockEntity.FUEL).stream().anyMatch(slot -> slot.getItem().is(BountifulCooking.USED_OIL));
	}

	private static float part(final int value, final int total) {
		return total == 0 ? 0.0F : Mth.clamp((float)value / total, 0.0F, 1.0F);
	}

	public boolean isHot() {
		return this.get(View.HOT) != 0;
	}

	public boolean isWorking() {
		return this.get(View.WORKING) != 0;
	}

	public boolean isPinned() {
		return this.get(View.PINNED) != 0;
	}

	/** 넣은 재료가 요리법에 있는지. */
	public boolean isKnown() {
		return this.get(View.KNOWN) != 0;
	}

	public boolean hasInput() {
		return this.slots.subList(0, INPUTS).stream().anyMatch(Slot::hasItem);
	}

	/** 만들 요리. 모르면 빈 아이템이다. */
	public ItemStack preview() {
		return itemById(this.get(View.PREVIEW));
	}

	/** 고정한 요리에서 이 칸에 넣을 재료의 보기. */
	public ItemStack pinnedIngredient(final int slot) {
		return itemById(this.data.get(View.INGREDIENTS.ordinal() + slot));
	}

	private static ItemStack itemById(final int id) {
		// 값은 부호 있는 16비트로 온다
		return new ItemStack(BuiltInRegistries.ITEM.byId(id & 0xFFFF));
	}

	@Override
	public boolean clickMenuButton(final Player player, final int button) {
		if (!(this.container instanceof MachineBlockEntity machine) || !(this.level instanceof ServerLevel serverLevel)) {
			return false;
		}
		switch (button) {
			case START -> machine.startOrStop(serverLevel);
			case PIN -> machine.pinOrUnpin(serverLevel);
			default -> {
				return false;
			}
		}
		return true;
	}

	/** 플레이어의 게임이 보낸 요청. 그 도구를 열어 둔 채인지 먼저 본다. */
	static void fill(final ServerPlayer player, final int containerId, final ResourceLocation recipe, final boolean many) {
		if (player.containerMenu instanceof MachineMenu menu && menu.containerId == containerId && !player.isSpectator() && menu.stillValid(player)) {
			menu.fill(player, recipe, many);
		}
	}

	/**
	 * 요리법 목록에서 누른 요리의 재료를 가방에서 옮긴다. 같은 요리의 재료가 이미 있으면 더 채우고, 다른 재료는 먼저 돌려준다.
	 *
	 * @param many 1개분이 아니라 가진 만큼 채울지
	 */
	void fill(final Player player, final ResourceLocation key, final boolean many) {
		if (!(this.container instanceof MachineBlockEntity machine) || !(this.level instanceof ServerLevel serverLevel)) {
			return;
		}
		CookingRecipe recipe = CookingRecipe.all(serverLevel).get(key);
		if (recipe == null || recipe.tool() != this.tool || !machine.canMake(key)) {
			return;
		}
		List<Slot> inputs = this.slots.subList(0, INPUTS);
		if (!recipe.matches(CookingRecipe.Input.of(this.tool, inputs.stream().map(Slot::getItem).toList()))) {
			for (int i = 0; i < INPUTS; i++) {
				this.quickMoveStack(player, i);
			}
			if (this.hasInput()) {
				// 가방이 꽉 차서 돌려주지 못했다
				return;
			}
			List<ItemStack> chosen = recipe.choose(this.carriedItems()).orElse(List.of());
			// 1개씩 먼저 놓아 칸마다 무엇을 채울지 정한다
			for (int i = 0; i < chosen.size(); i++) {
				ItemStack one = chosen.get(i).copyWithCount(1);
				this.take(one, 1);
				inputs.get(i).set(one);
			}
			if (!many) {
				return;
			}
		}
		// 칸마다 같은 수를 더해, 한 재료만 남지 않게 한다
		List<Slot> filled = this.slotsToFill();
		int more = filled.stream().mapToInt(slot -> Math.min(slot.getItem().getMaxStackSize() - slot.getItem().getCount(), this.countCarried(slot.getItem()))).min().orElse(0);
		more = many ? more : Math.min(more, 1);
		if (more > 0) {
			for (Slot slot : filled) {
				this.take(slot.getItem(), more);
				slot.getItem().grow(more);
				slot.setChanged();
			}
		}
	}

	/** 재료마다 더 채울 칸 하나씩. 같은 재료를 여러 칸에 나누어 넣었으면 가장 적게 든 칸만 고른다. */
	private List<Slot> slotsToFill() {
		List<Slot> chosen = new ArrayList<>();
		this.slots.subList(0, INPUTS).stream().filter(Slot::hasItem).sorted(Comparator.comparingInt(slot -> slot.getItem().getCount())).forEach(slot -> {
			if (chosen.stream().noneMatch(other -> ItemStack.isSameItemSameComponents(other.getItem(), slot.getItem()))) {
				chosen.add(slot);
			}
		});
		return chosen;
	}

	/** 요리법 목록에서 쓸 수 있는 아이템: 재료 칸과 가방. */
	public Stream<ItemStack> usableItems() {
		return Stream.concat(this.slots.subList(0, INPUTS).stream(), this.carriedSlots()).map(Slot::getItem);
	}

	private Stream<Slot> carriedSlots() {
		return this.slots.subList(INVENTORY_START, this.slots.size()).stream();
	}

	/** 가방에 든 서로 다른 아이템. 귀한 재료를 먼저 쓰지 않도록 많이 가진 것이 앞에 온다. */
	private List<ItemStack> carriedItems() {
		return CookingRecipe.Input.of(this.tool, this.carriedSlots().map(Slot::getItem).toList()).items().stream()
			.sorted(Comparator.comparingInt(this::countCarried).reversed()).toList();
	}

	private int countCarried(final ItemStack kind) {
		return this.carriedSlots().map(Slot::getItem).filter(stack -> ItemStack.isSameItemSameComponents(stack, kind)).mapToInt(ItemStack::getCount).sum();
	}

	/** 가방에서 그만큼 없앤다. 있는지는 먼저 세어 본다. */
	private void take(final ItemStack kind, final int count) {
		int left = count;
		for (Slot slot : this.carriedSlots().toList()) {
			if (left > 0 && ItemStack.isSameItemSameComponents(slot.getItem(), kind)) {
				left -= slot.remove(left).getCount();
				slot.setChanged();
			}
		}
	}

	@Override
	public ItemStack quickMoveStack(final Player player, final int index) {
		Slot slot = this.slots.get(index);
		ItemStack stack = slot.getItem();
		if (stack.isEmpty()) {
			return ItemStack.EMPTY;
		}
		ItemStack before = stack.copy();
		boolean moved;
		if (index < INVENTORY_START) {
			moved = this.moveItemStackTo(stack, INVENTORY_START, this.slots.size(), true);
		} else {
			moved = this.moveItemStackTo(stack, 0, MachineBlockEntity.INPUTS, false)
				|| this.tool.hasFuelSlot() && this.moveItemStackTo(stack, MachineBlockEntity.FUEL, INVENTORY_START, false)
				|| (index < HOTBAR_START ? this.moveItemStackTo(stack, HOTBAR_START, this.slots.size(), false) : this.moveItemStackTo(stack, INVENTORY_START, HOTBAR_START, false));
		}
		if (!moved) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.set(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		slot.onTake(player, before);
		return before;
	}

	@Override
	public boolean stillValid(final Player player) {
		return this.container.stillValid(player);
	}
}
