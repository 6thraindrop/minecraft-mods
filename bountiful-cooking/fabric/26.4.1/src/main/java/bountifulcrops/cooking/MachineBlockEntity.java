package bountifulcrops.cooking;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import org.jspecify.annotations.Nullable;

/**
 * 화면이 있는 도구의 재료와 진행 상태.
 * 시작을 누르면 재료가 떨어지거나 바뀔 때까지 같은 요리를 이어서 만든다. 요리를 고정하면 재료가 모일 때마다 저절로 시작한다.
 */
public class MachineBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, Fire.User {
	static final int INPUTS = CookingRecipe.MAX_INGREDIENTS;
	static final int RESULT = INPUTS;
	/** 빈 양동이와 빈 병처럼 재료를 쓰고 남은 것. */
	static final int LEFTOVERS = RESULT + 1;
	static final int LEFTOVER_COUNT = 2;
	/** 오븐의 연료나 튀김기의 기름. */
	static final int FUEL = LEFTOVERS + LEFTOVER_COUNT;
	static final int SIZE = FUEL + 1;
	/** 요리법에 없는 재료로 이상한 음식을 만드는 데 걸리는 틱. */
	static final int STRANGE_TIME = 100;
	/** 오븐에서 마지막 요리가 나온 뒤 타기까지의 틱. */
	static final int BURNS_AFTER = 600;
	/** 기름을 한 번 부어 튀길 수 있는 횟수. */
	public static final int FRIES = 8;
	private static final int[] FILLED = IntStream.concat(IntStream.range(0, INPUTS), IntStream.of(FUEL)).toArray();
	private static final int[] EMPTIED = IntStream.range(RESULT, FUEL).toArray();

	private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
	private @Nullable ResourceKey<Recipe<?>> running;
	private @Nullable ResourceKey<Recipe<?>> pinned;
	/** 요리법에 없는 재료로 시작해서 이상한 음식을 만드는 중인지. */
	private boolean strange;
	private int progress;
	private int total;
	/** 오븐은 연료가 탈 틱, 튀김기는 부은 기름으로 더 튀길 수 있는 횟수. */
	private int burning;
	private int burnTotal;
	/** 결과가 나온 뒤 불이 켜져 있던 틱. */
	private int left;
	private boolean hot;
	/** 지금 재료에 맞는 조리법. 재료나 데이터가 바뀌었을 때만 다시 찾는다. */
	private @Nullable RecipeHolder<CookingRecipe> match;
	private boolean stale = true;
	private @Nullable RecipeManager searched;

	/** 화면에 보내는 값의 순서. */
	enum View {
		PROGRESS, TOTAL, BURNING, BURN_TOTAL, HOT, WORKING, PINNED, KNOWN, OILED, PREVIEW, INGREDIENTS;

		static final int COUNT = INGREDIENTS.ordinal() + INPUTS;
	}

	private final ContainerData view = new ContainerData() {
		@Override
		public int get(final int id) {
			MachineBlockEntity machine = MachineBlockEntity.this;
			if (id >= View.INGREDIENTS.ordinal()) {
				return machine.pinnedRecipe().map(CookingRecipe::ingredients)
					.filter(list -> id - View.INGREDIENTS.ordinal() < list.size())
					.flatMap(list -> list.get(id - View.INGREDIENTS.ordinal()).items().findFirst())
					.map(Holder::value).map(BuiltInRegistries.ITEM::getId).orElse(0);
			}
			return switch (View.values()[id]) {
				case PROGRESS -> machine.progress;
				case TOTAL -> machine.total;
				case BURNING -> machine.burning;
				case BURN_TOTAL -> machine.burnTotal;
				case HOT -> machine.hot ? 1 : 0;
				case WORKING -> machine.running != null || machine.strange ? 1 : 0;
				case PINNED -> machine.pinned != null ? 1 : 0;
				case KNOWN -> machine.match != null ? 1 : 0;
				case OILED -> machine.hasOil() ? 1 : 0;
				default -> machine.pinnedRecipe().or(() -> Optional.ofNullable(machine.match).map(RecipeHolder::value))
					.map(recipe -> BuiltInRegistries.ITEM.getId(recipe.result().typeHolder().value())).orElse(0);
			};
		}

		@Override
		public void set(final int id, final int value) {
		}

		@Override
		public int getCount() {
			return View.COUNT;
		}
	};

	MachineBlockEntity(final BlockPos pos, final BlockState state) {
		super(BountifulCooking.MACHINE_ENTITY, pos, state);
	}

	Tool tool() {
		return ((KitchenBlock)this.getBlockState().getBlock()).tool();
	}

	// ---- 요리 ----

	void tick(final ServerLevel level) {
		this.findRecipe(level);
		this.chooseWork();
		boolean ready = this.canWork();
		this.hot = switch (this.tool()) {
			case OVEN -> this.burnFuel(level, ready);
			case COOKING_POT, STEAMER, FRYER -> Fire.under(level, this.worldPosition);
			default -> true;
		};
		if (this.running == null && !this.strange) {
			this.progress = 0;
			this.total = 0;
		} else if (ready && this.hot) {
			if (this.tool() == Tool.FRYER && this.burning == 0) {
				this.pourOil();
			}
			this.total = this.strange ? STRANGE_TIME : this.match.value().time();
			if (++this.progress >= this.total) {
				this.finish(level);
			}
			this.saveSoon();
		}
		if (this.tool() == Tool.OVEN) {
			this.burnLeftFood();
		}
		boolean lit = this.tool() == Tool.OVEN ? this.burning > 0 : ready && this.hot;
		if (lit != this.getBlockState().getValue(KitchenBlock.LIT)) {
			level.setBlock(this.worldPosition, this.getBlockState().setValue(KitchenBlock.LIT, lit), Block.UPDATE_ALL);
		}
	}

	/** 만들 것과 결과를 놓을 자리가 있고, 튀김기면 기름도 있는지. */
	private boolean canWork() {
		return (this.strange || this.running != null && this.match != null) && this.hasRoom() && (this.tool() != Tool.FRYER || this.hasOil());
	}

	private void findRecipe(final ServerLevel level) {
		if (this.stale || this.searched != level.recipeAccess()) {
			this.stale = false;
			this.searched = level.recipeAccess();
			this.match = CookingRecipe.find(level, this.input()).orElse(null);
			if (this.pinned != null && this.pinnedRecipe().isEmpty()) {
				// 조리법을 주던 작물 모드나 데이터가 없어졌다
				this.pinned = null;
			}
		}
	}

	private void chooseWork() {
		ResourceKey<Recipe<?>> before = this.running;
		if (this.pinned != null) {
			this.strange = false;
			this.running = this.match != null && this.match.id().equals(this.pinned) ? this.pinned : null;
		} else if (this.running != null && (this.match == null || !this.match.id().equals(this.running))) {
			this.running = null;
		}
		if (this.strange && (this.match != null || this.input().isEmpty())) {
			this.strange = false;
		}
		if (this.running == null || !this.running.equals(before)) {
			this.progress = this.strange ? this.progress : 0;
		}
	}

	private CookingRecipe.Input input() {
		return CookingRecipe.Input.of(this.tool(), this.items.subList(0, INPUTS));
	}

	/** 시작 버튼. 이미 만드는 중이면 멈춘다. */
	void startOrStop(final ServerLevel level) {
		if (this.pinned != null) {
			return;
		}
		this.findRecipe(level);
		if (this.running != null || this.strange) {
			this.running = null;
			this.strange = false;
		} else if (this.match != null) {
			this.running = this.match.id();
		} else {
			this.strange = !this.input().isEmpty();
		}
		this.progress = 0;
		this.setChanged();
	}

	/** 고정 버튼. 지금 넣은 재료의 요리를 고정하거나 푼다. */
	void pinOrUnpin(final ServerLevel level) {
		this.findRecipe(level);
		if (this.pinned != null) {
			this.pinned = null;
			this.running = null;
		} else if (this.match != null) {
			this.pinned = this.match.id();
			this.sortInputs(level, this.match.value());
		}
		this.setChanged();
	}

	/** 고정하면 칸마다 받는 재료가 정해지므로 그 순서로 옮긴다. */
	private void sortInputs(final ServerLevel level, final CookingRecipe recipe) {
		NonNullList<ItemStack> loose = NonNullList.create();
		for (int i = 0; i < INPUTS; i++) {
			if (!this.items.get(i).isEmpty()) {
				loose.add(this.items.get(i));
			}
			this.items.set(i, ItemStack.EMPTY);
		}
		List<ItemStack> chosen = recipe.choose(CookingRecipe.Input.of(this.tool(), loose).items()).orElse(List.of());
		for (int i = 0; i < chosen.size(); i++) {
			ItemStack slot = chosen.get(i).copyAndClear();
			this.items.set(i, slot);
			// 여러 칸에 나누어 넣은 같은 재료를 모은다
			for (ItemStack stack : loose) {
				if (ItemStack.isSameItemSameComponents(slot, stack)) {
					int moved = Math.min(stack.getCount(), slot.getMaxStackSize() - slot.getCount());
					slot.grow(moved);
					stack.shrink(moved);
				}
			}
		}
		// 한 칸에 다 들어가지 않은 것은 떨군다
		Containers.dropContents(level, this.worldPosition, loose);
	}

	/** 다른 요리를 고정해 두지 않았는지. */
	boolean canMake(final ResourceKey<Recipe<?>> recipe) {
		return this.pinned == null || this.pinned.equals(recipe);
	}

	private Optional<CookingRecipe> pinnedRecipe() {
		return this.pinned == null || !(this.level instanceof ServerLevel serverLevel)
			? Optional.empty()
			: serverLevel.recipeAccess().byKey(this.pinned).map(RecipeHolder::value).filter(CookingRecipe.class::isInstance).map(CookingRecipe.class::cast);
	}

	private ItemStack result() {
		return this.strange ? new ItemStack(BountifulCooking.STRANGE_FOOD) : this.match.value().result().create();
	}

	private boolean hasRoom() {
		ItemStack made = this.result();
		ItemStack slot = this.items.get(RESULT);
		if (!slot.isEmpty() && !(ItemStack.isSameItemSameComponents(slot, made) && slot.getCount() + made.getCount() <= slot.getMaxStackSize())) {
			return false;
		}
		// 남은 것을 넣어 보고 자리가 있는지 본다
		NonNullList<ItemStack> spare = NonNullList.create();
		for (int i = 0; i < LEFTOVER_COUNT; i++) {
			spare.add(this.items.get(LEFTOVERS + i).copy());
		}
		return this.leftovers().allMatch(stack -> put(spare, 0, stack));
	}

	/** 한 번 만들 때 남는 그릇들. */
	private Stream<ItemStack> leftovers() {
		return this.input().items().stream().map(stack -> stack.getItem().getCraftingRemainder()).filter(Objects::nonNull).map(ItemStackTemplate::create);
	}

	private static boolean put(final List<ItemStack> slots, final int first, final ItemStack stack) {
		for (int i = first; i < first + LEFTOVER_COUNT; i++) {
			ItemStack slot = slots.get(i);
			if (slot.isEmpty()) {
				slots.set(i, stack.copy());
				return true;
			}
			if (ItemStack.isSameItemSameComponents(slot, stack) && slot.getCount() + stack.getCount() <= slot.getMaxStackSize()) {
				slot.grow(stack.getCount());
				return true;
			}
		}
		return false;
	}

	/** 남은 그릇을 제 칸에 넣는다. 연료의 그릇이 먼저 자리를 차지했을 수 있으므로, 자리가 없으면 옆에 떨군다. */
	private void putLeftover(final ServerLevel level, final ItemStack stack) {
		if (!put(this.items, LEFTOVERS, stack)) {
			Block.popResource(level, this.worldPosition, stack);
		}
	}

	private void finish(final ServerLevel level) {
		ItemStack made = this.result();
		List<ItemStack> spare = this.leftovers().toList();
		// 같은 재료를 여러 칸에 나누어 넣었으면 앞 칸의 것부터 쓴다
		this.input().items().forEach(stack -> stack.shrink(1));
		spare.forEach(stack -> this.putLeftover(level, stack));
		if (this.items.get(RESULT).isEmpty()) {
			this.items.set(RESULT, made);
		} else {
			this.items.get(RESULT).grow(made.getCount());
		}
		if (this.tool() == Tool.FRYER && --this.burning == 0) {
			this.putLeftover(level, new ItemStack(BountifulCooking.USED_OIL));
		}
		this.progress = 0;
		this.left = 0;
		if (this.strange) {
			// 잘못 섞은 재료는 한 번만 쓰고 멈춘다
			this.strange = false;
		}
		this.setChanged();
	}

	// ---- 기름 ----

	/** 부어 둔 기름이 있거나 새로 부을 수 있는지. 폐식용유를 꺼내기 전에는 새 기름을 붓지 않는다. */
	private boolean hasOil() {
		return this.burning > 0 || !this.items.get(FUEL).isEmpty() && this.items.subList(LEFTOVERS, FUEL).stream().noneMatch(stack -> stack.is(BountifulCooking.USED_OIL));
	}

	private void pourOil() {
		this.items.get(FUEL).shrink(1);
		this.burning = FRIES;
		this.burnTotal = FRIES;
		this.setChanged();
	}

	// ---- 불 ----

	/** 오븐의 연료를 태운다. 구울 것이 있거나 위에 놓은 도구가 불을 쓸 때만 새 연료를 쓴다. */
	private boolean burnFuel(final ServerLevel level, final boolean ready) {
		if (this.burning > 0) {
			this.burning--;
			this.saveSoon();
		}
		if (this.burning == 0 && (ready || level.getBlockEntity(this.worldPosition.above()) instanceof Fire.User above && above.wantsFire())) {
			ItemStack fuel = this.items.get(FUEL);
			int time = ResolvableInt.getFromItem(fuel, DataComponents.COOKING_FUEL, CookingFuel::burnTime, this.getLootContext(level), 0);
			if (time > 0) {
				this.burning = time;
				this.burnTotal = time;
				ItemStackTemplate remainder = fuel.getItem().getCraftingRemainder();
				fuel.shrink(1);
				if (remainder != null) {
					this.putLeftover(level, remainder.create());
				}
				this.setChanged();
			}
		}
		return this.burning > 0;
	}

	/** 결과 칸에 오래 둔 요리는 탄다. 불이 꺼져 있으면 타지 않는다. */
	private void burnLeftFood() {
		ItemStack food = this.items.get(RESULT);
		if (food.isEmpty() || food.is(BountifulCooking.BURNT_FOOD) || food.is(BountifulCooking.STRANGE_FOOD)) {
			this.left = 0;
		} else if (this.hot && ++this.left >= BURNS_AFTER) {
			this.items.set(RESULT, new ItemStack(BountifulCooking.BURNT_FOOD, food.getCount()));
			this.left = 0;
			this.setChanged();
		}
	}

	@Override
	public boolean wantsFire() {
		return this.tool().needsFire && this.canWork();
	}

	// ---- 칸 ----

	/** 이 칸에 넣을 수 있는지. 고정했으면 그 자리의 재료만 받는다. */
	@Override
	public boolean canPlaceItem(final int slot, final ItemStack stack) {
		if (slot == FUEL) {
			return isFuel(this.tool(), stack);
		}
		if (slot >= INPUTS || !isIngredient(this.tool(), stack)) {
			return false;
		}
		return this.pinnedRecipe().map(recipe -> slot < recipe.ingredients().size() && recipe.ingredients().get(slot).test(stack)).orElse(true);
	}

	/** 오븐의 연료나 튀김기의 기름인지. */
	static boolean isFuel(final Tool tool, final ItemStack stack) {
		return tool == Tool.OVEN ? stack.has(DataComponents.COOKING_FUEL) : tool == Tool.FRYER && stack.is(BountifulCooking.FRYING_OILS);
	}

	/** 튀김기의 기름은 재료 칸이 아니라 기름 칸에 넣는다. */
	static boolean isIngredient(final Tool tool, final ItemStack stack) {
		return stack.is(BountifulCooking.INGREDIENTS) && (tool != Tool.FRYER || !isFuel(tool, stack));
	}

	/** 위와 옆으로 넣고 아래로 뺀다. */
	@Override
	public int[] getSlotsForFace(final Direction face) {
		return face == Direction.DOWN ? EMPTIED : FILLED;
	}

	@Override
	public boolean canPlaceItemThroughFace(final int slot, final ItemStack stack, final @Nullable Direction face) {
		return this.canPlaceItem(slot, stack);
	}

	@Override
	public boolean canTakeItemThroughFace(final int slot, final ItemStack stack, final Direction face) {
		return slot >= RESULT && slot < FUEL;
	}

	@Override
	public void setChanged() {
		super.setChanged();
		this.stale = true;
	}

	/** 시간만 지났을 때. 조리법을 다시 찾거나 비교기를 깨우지 않고 저장할 것만 알린다. */
	private void saveSoon() {
		if (this.level != null) {
			this.level.blockEntityChanged(this.worldPosition);
		}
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
		this.stale = true;
	}

	@Override
	protected Component getDefaultName() {
		return this.getBlockState().getBlock().getName();
	}

	@Override
	protected AbstractContainerMenu createMenu(final int containerId, final Inventory inventory) {
		return new MachineMenu(this.tool(), containerId, inventory, this, this.view);
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
		ContainerHelper.loadAllItems(input, this.items);
		this.running = input.read("running", Recipe.KEY_CODEC).orElse(null);
		this.pinned = input.read("pinned", Recipe.KEY_CODEC).orElse(null);
		this.strange = input.getBooleanOr("strange", false);
		this.progress = input.getIntOr("progress", 0);
		this.burning = input.getIntOr("burning", 0);
		this.burnTotal = input.getIntOr("burn_total", 0);
		this.left = input.getIntOr("left", 0);
		this.stale = true;
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items);
		output.storeNullable("running", Recipe.KEY_CODEC, this.running);
		output.storeNullable("pinned", Recipe.KEY_CODEC, this.pinned);
		output.putBoolean("strange", this.strange);
		output.putInt("progress", this.progress);
		output.putInt("burning", this.burning);
		output.putInt("burn_total", this.burnTotal);
		output.putInt("left", this.left);
	}
}
