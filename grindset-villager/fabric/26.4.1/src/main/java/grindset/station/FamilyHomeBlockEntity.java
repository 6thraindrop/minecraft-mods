package grindset.station;

import grindset.GrindsetVillager;
import grindset.registry.SimpleLife;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypeIds;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** 등록한 두 주민이 걷거나 서로를 찾지 않고 아기를 낳는다. 필요한 양, 빈 침대, 쉬는 시간은 바닐라와 같다. */
public class FamilyHomeBlockEntity extends StationBlockEntity {
	/** 바닐라에서 부모가 한 명씩 먹는 12의 두 배. */
	public static final int FOOD_NEEDED = 24;
	public static final TagKey<Item> BREAD = TagKey.create(Registries.ITEM, GrindsetVillager.id("family_home_bread"));
	public static final TagKey<Item> VEGETABLES = TagKey.create(Registries.ITEM, GrindsetVillager.id("family_home_vegetables"));
	private static final int BREAD_POINTS = 4;
	private static final int VEGETABLE_POINTS = 1;
	private static final int PARENT_REST = 6000;
	private static final int BABY_AGE = -24000;
	private static final byte HEARTS = 12;
	private static final int CHECK_INTERVAL = 100;
	private static final Predicate<Holder<PoiType>> BED = type -> type.is(PoiTypeIds.HOME);

	public FamilyHomeBlockEntity(final BlockPos pos, final BlockState state) {
		super(Station.FAMILY_HOME, pos, state);
	}

	@Override
	public void tick(final ServerLevel level) {
		if (level.getGameTime() % CHECK_INTERVAL == 0 && this.status(level) == Status.WORKING) {
			List<Villager> parents = this.residents(level);
			this.breed(level, parents.get(0), parents.get(1));
		}
	}

	@Override
	public Status status(final ServerLevel level) {
		List<Villager> parents = this.residents(level);
		if (parents.size() < Station.FAMILY_HOME.limit) {
			return Status.NEEDS_VILLAGERS;
		}

		if (this.getItems().stream().mapToInt(FamilyHomeBlockEntity::food).sum() < FOOD_NEEDED) {
			return Status.NEEDS_FOOD;
		}

		if (level.getPoiManager().findClosest(BED, this.worldPosition, SimpleLife.RANGE, PoiManager.Occupancy.HAS_SPACE).isEmpty()) {
			return Status.NEEDS_BED;
		}

		return parents.stream().allMatch(parent -> parent.getAge() == 0) ? Status.WORKING : Status.NOT_READY;
	}

	private void breed(final ServerLevel level, final Villager one, final Villager two) {
		Villager baby = one.getBreedOffspring(level, two);
		Optional<BlockPos> bed = baby == null ? Optional.empty() : level.getPoiManager().take(BED, (type, pos) -> true, this.worldPosition, SimpleLife.RANGE);
		if (bed.isEmpty()) {
			return;
		}

		this.eat();
		one.setAge(PARENT_REST);
		two.setAge(PARENT_REST);
		baby.setAge(BABY_AGE);
		baby.snapTo(one.getX(), one.getY(), one.getZ(), 0.0F, 0.0F);
		baby.getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(level.dimension(), bed.get()));
		level.addFreshEntityWithPassengers(baby);
		level.broadcastEntityEvent(baby, HEARTS);
	}

	private void eat() {
		int left = FOOD_NEEDED;
		for (ItemStack stack : this.getItems()) {
			while (left > 0 && food(stack) > 0) {
				left -= food(stack) / stack.getCount();
				stack.shrink(1);
			}
		}

		this.setChanged();
	}

	/** 묶음 전체의 음식 점수. 아이템마다 정하지 않고 빵과 채소라는 종류만 본다. */
	private static int food(final ItemStack stack) {
		return (stack.is(BREAD) ? BREAD_POINTS : stack.is(VEGETABLES) ? VEGETABLE_POINTS : 0) * stack.getCount();
	}

	@Override
	public boolean canPlaceItem(final int slot, final ItemStack stack) {
		return food(stack) > 0;
	}

	/** 음식을 아래 깔때기가 도로 빼 가지 않게 한다. */
	@Override
	public boolean canTakeItem(final Container into, final int slot, final ItemStack stack) {
		return food(stack) == 0;
	}
}
