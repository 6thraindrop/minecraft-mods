package bountifulcrops.cooking;

import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.slf4j.Logger;

/** 도마나 프라이팬에 올린 재료. 프라이팬은 다 된 요리가 첫 칸에 놓인다. */
public class HandToolBlockEntity extends BlockEntity implements Fire.User {
	/** 도마에서 요리 하나를 끝내는 칼질이나 손반죽 수. */
	public static final int CUTS = 3;
	/** 프라이팬의 요리가 다 된 뒤 타기까지의 틱. */
	static final int BURNS_AFTER = 200;
	private static final Logger LOGGER = LogUtils.getLogger();
	private final NonNullList<ItemStack> items = NonNullList.withSize(CookingRecipe.MAX_INGREDIENTS, ItemStack.EMPTY);
	private int cuts;
	private boolean frying;
	private boolean done;
	/** 볶은 틱. 다 된 뒤에는 불 위에 둔 틱. */
	private int progress;
	/** 볶는 데 걸리는 틱. */
	private int total;

	HandToolBlockEntity(final BlockPos pos, final BlockState state) {
		super(BountifulCooking.HAND_TOOL_ENTITY, pos, state);
	}

	public List<ItemStack> items() {
		return this.items;
	}

	boolean isEmpty() {
		return this.items.stream().allMatch(ItemStack::isEmpty);
	}

	boolean isDone() {
		return this.done;
	}

	@Override
	public boolean wantsFire() {
		return this.frying && !this.done;
	}

	private Tool tool() {
		return ((KitchenBlock)this.getBlockState().getBlock()).tool();
	}

	/** 재료마다 1개씩만 쓰므로 이미 올린 것은 더 올리지 않는다. */
	boolean canAdd(final ItemStack stack) {
		return !this.frying && this.items.stream().anyMatch(ItemStack::isEmpty) && this.items.stream().noneMatch(item -> ItemStack.isSameItemSameComponents(item, stack));
	}

	void add(final ItemStack stack) {
		for (int i = 0; i < this.items.size(); i++) {
			if (this.items.get(i).isEmpty()) {
				this.items.set(i, stack);
				this.cuts = 0;
				this.changed();
				return;
			}
		}
	}

	/** 다 된 요리나 마지막에 올린 재료를 꺼낸다. 볶는 중이었으면 멈춘다. */
	ItemStack takeOne(final ServerLevel level) {
		for (int i = this.items.size() - 1; i >= 0; i--) {
			ItemStack stack = this.items.get(i);
			if (!stack.isEmpty()) {
				this.items.set(i, ItemStack.EMPTY);
				this.cuts = 0;
				this.stopFrying();
				this.changed();
				return stack;
			}
		}
		return ItemStack.EMPTY;
	}

	/** 칼질 한 번. 요리가 끝나면 참이다. */
	boolean cut(final ServerLevel level) {
		level.playSound(null, this.worldPosition, SoundEvents.PUMPKIN_CARVE, SoundSource.BLOCKS, 0.7F, 1.3F);
		return this.work(level);
	}

	/** 빈손으로 반죽 한 번. 도마에 올린 것이 손으로 만드는 것이 아니면 아무 일도 없고 거짓이다. */
	boolean knead(final ServerLevel level) {
		if (this.tool() != Tool.CUTTING_BOARD || this.find(level).filter(recipe -> recipe.value().byHand()).isEmpty()) {
			return false;
		}
		level.playSound(null, this.worldPosition, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 0.5F, 0.8F);
		this.work(level);
		return true;
	}

	private boolean work(final ServerLevel level) {
		if (++this.cuts < CUTS) {
			this.setChanged();
			return false;
		}
		this.cuts = 0;
		ItemStack result = this.find(level).map(recipe -> recipe.value().result().create()).orElseGet(() -> new ItemStack(BountifulCooking.STRANGE_FOOD));
		this.useUp(level);
		this.changed();
		Block.popResource(level, this.worldPosition, result);
		return true;
	}

	void startFrying() {
		if (this.frying || !(this.level instanceof ServerLevel serverLevel)) {
			return;
		}
		this.frying = true;
		this.progress = 0;
		this.total = this.find(serverLevel).map(recipe -> recipe.value().time()).orElse(MachineBlockEntity.STRANGE_TIME);
		this.changed();
	}

	private void stopFrying() {
		this.frying = false;
		this.done = false;
		this.progress = 0;
	}

	void tick(final ServerLevel level) {
		boolean hot = this.frying && Fire.under(level, this.worldPosition);
		if (hot) {
			this.progress++;
			if (!this.done && this.progress >= this.total) {
				ItemStack result = this.find(level).map(recipe -> recipe.value().result().create()).orElseGet(() -> new ItemStack(BountifulCooking.STRANGE_FOOD));
				this.useUp(level);
				this.items.set(0, result);
				this.done = true;
				this.progress = 0;
				this.changed();
				level.playSound(null, this.worldPosition, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.BLOCKS, 0.3F, 1.6F);
			} else if (this.done && this.progress == BURNS_AFTER && !this.items.getFirst().is(BountifulCooking.STRANGE_FOOD)) {
				this.items.set(0, new ItemStack(BountifulCooking.BURNT_FOOD, this.items.getFirst().getCount()));
				this.changed();
				level.playSound(null, this.worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.2F);
			}
			// 시간만 지났을 때는 비교기를 깨우지 않고 저장할 것만 알린다
			level.blockEntityChanged(this.worldPosition);
		}
		if (hot != this.getBlockState().getValue(KitchenBlock.LIT)) {
			level.setBlock(this.worldPosition, this.getBlockState().setValue(KitchenBlock.LIT, hot), Block.UPDATE_ALL);
		}
	}

	private Optional<RecipeHolder<CookingRecipe>> find(final ServerLevel level) {
		return CookingRecipe.find(level, CookingRecipe.Input.of(this.tool(), this.items));
	}

	/** 재료를 모두 쓰고, 양동이나 병처럼 남는 것은 옆에 떨군다. */
	private void useUp(final ServerLevel level) {
		for (int i = 0; i < this.items.size(); i++) {
			ItemStackTemplate left = this.items.get(i).getItem().getCraftingRemainder();
			this.items.set(i, ItemStack.EMPTY);
			if (left != null) {
				Block.popResource(level, this.worldPosition, left.create());
			}
		}
	}

	private void changed() {
		this.setChanged();
		if (this.level != null) {
			this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_ALL);
		}
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.items.clear();
		ContainerHelper.loadAllItems(input, this.items);
		this.cuts = input.getIntOr("cuts", 0);
		this.frying = input.getBooleanOr("frying", false);
		this.done = input.getBooleanOr("done", false);
		this.progress = input.getIntOr("progress", 0);
		this.total = input.getIntOr("total", 0);
	}

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		ContainerHelper.saveAllItems(output, this.items, true);
		output.putInt("cuts", this.cuts);
		output.putBoolean("frying", this.frying);
		output.putBoolean("done", this.done);
		output.putInt("progress", this.progress);
		output.putInt("total", this.total);
	}

	@Override
	public ClientboundBlockEntityDataPacket getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	/** 올린 재료를 보여 주는 데 필요한 것만 보낸다. */
	@Override
	public CompoundTag getUpdateTag(final HolderLookup.Provider registries) {
		try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(this.problemPath(), LOGGER)) {
			TagValueOutput output = TagValueOutput.createWithContext(reporter, registries);
			ContainerHelper.saveAllItems(output, this.items, true);
			output.putBoolean("frying", this.frying);
			output.putBoolean("done", this.done);
			return output.buildResult();
		}
	}

	@Override
	public void preRemoveSideEffects(final BlockPos pos, final BlockState state) {
		if (this.level != null) {
			Containers.dropContents(this.level, pos, this.items);
		}
	}
}
