package grindset.station;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** 농부들이 수확물을 가져다 놓는 곳. 빈 밭에 심을 씨앗도 여기서 가져간다. */
public class GranaryBlockEntity extends StationBlockEntity {
	private final Map<UUID, FarmWork> works = new HashMap<>();

	public GranaryBlockEntity(final BlockPos pos, final BlockState state) {
		super(Station.GRANARY, pos, state);
	}

	@Override
	public void tick(final ServerLevel level) {
		// 여러 농장이 한 틱에 몰리지 않게 자리마다 다른 때에 한다
		if ((level.getGameTime() + this.worldPosition.hashCode()) % FarmWork.PACE != 0) {
			return;
		}

		List<Villager> farmers = this.residents(level);
		this.works.keySet().removeIf(id -> farmers.stream().noneMatch(farmer -> farmer.getUUID().equals(id)));
		for (Villager farmer : farmers) {
			this.works.computeIfAbsent(farmer.getUUID(), id -> new FarmWork(this, farmer)).tick(level);
		}
	}

	@Override
	public Status status(final ServerLevel level) {
		if (this.residents(level).isEmpty()) {
			return Status.NEEDS_VILLAGERS;
		}

		if (this.getItems().stream().noneMatch(ItemStack::isEmpty)) {
			return Status.FULL;
		}

		// 농부가 막 등록했거나 월드를 막 열었으면 아직 퇴비통을 찾아보지 않았다
		return !this.works.isEmpty() && this.works.values().stream().allMatch(FarmWork::lacksComposter) ? Status.NEEDS_COMPOSTER : Status.WORKING;
	}

	/** 다른 농부가 이미 가고 있는 칸인지. */
	boolean isTaken(final BlockPos pos, final FarmWork by) {
		return this.works.values().stream().anyMatch(work -> work != by && pos.equals(work.target()));
	}

	/** 조건에 맞는 씨앗을 최대 {@code count}개 꺼낸다. 없으면 빈 묶음이다. */
	ItemStack takeSeeds(final Predicate<ItemStack> wanted, final int count) {
		for (ItemStack stack : this.getItems()) {
			if (!stack.isEmpty() && wanted.test(stack)) {
				this.setChanged();
				return stack.split(count);
			}
		}

		return ItemStack.EMPTY;
	}

	boolean hasSeeds(final Predicate<ItemStack> wanted) {
		return this.getItems().stream().anyMatch(stack -> !stack.isEmpty() && wanted.test(stack));
	}

	@Override
	public boolean canPlaceItem(final int slot, final ItemStack stack) {
		return FarmWork.isSeed(stack);
	}
}
