package bountifulcrops.core;

import java.util.function.Predicate;
import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditions;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

/** 풀을 부수면 그 바이옴에 맞는 작물의 씨앗이 나오게 한다. 이 버전에서는 전리품 표를 고칠 때 바이옴 목록을 볼 수 없어서, 부순 자리를 직접 본다. */
final class GrassSeedDrops {
	/** 풀을 부술 때 씨앗이 나올 확률. 작물 모드를 몇 개 깔아도 같다. */
	private static final float GRASS_SEED_CHANCE = 0.03F;

	private GrassSeedDrops() {
	}

	static void register() {
		LootTableEvents.MODIFY.register((resources, tables, key, table, source) -> {
			if (!source.isBuiltin() || CropPack.GRASS_SEEDS.isEmpty()) {
				return;
			}
			if (Blocks.GRASS.getLootTable().equals(key)) {
				table.withPool(grassSeeds());
			} else if (Blocks.TALL_GRASS.getLootTable().equals(key)) {
				table.withPool(grassSeeds().when(only(GrassSeedDrops::otherHalfIsThere)));
			}
		});
	}

	/** 그 바이옴의 기후에 맞는 씨앗 가운데 하나가 나온다. 바닐라 씨앗처럼 가위로 캐면 나오지 않는다. */
	private static LootPool.Builder grassSeeds() {
		LootPool.Builder pool = LootPool.lootPool()
			.when(only(context -> !context.getParamOrNull(LootContextParams.TOOL).is(Items.SHEARS)))
			.when(LootItemRandomChanceCondition.randomChance(GRASS_SEED_CHANCE));
		for (CropPack.GrassSeed seed : CropPack.GRASS_SEEDS) {
			pool.add(LootItem.lootTableItem(seed.item()).when(only(context -> seed.climate().matches(context.getLevel().getBiome(pos(context))))));
		}
		return pool;
	}

	/** 키 큰 풀은 한 칸을 부수면 나머지 칸도 부서진다. 바닐라 씨앗처럼 먼저 부순 칸에서만 나오게 한다. */
	private static boolean otherHalfIsThere(final LootContext context) {
		BlockPos pos = pos(context);
		return isTallGrass(context, pos.above(), DoubleBlockHalf.UPPER) || isTallGrass(context, pos.below(), DoubleBlockHalf.LOWER);
	}

	private static boolean isTallGrass(final LootContext context, final BlockPos pos, final DoubleBlockHalf half) {
		BlockState state = context.getLevel().getBlockState(pos);
		return state.is(Blocks.TALL_GRASS) && state.getValue(DoublePlantBlock.HALF) == half;
	}

	private static BlockPos pos(final LootContext context) {
		return BlockPos.containing(context.getParamOrNull(LootContextParams.ORIGIN));
	}

	private static LootItemCondition.Builder only(final Predicate<LootContext> test) {
		return () -> new Only(test);
	}

	/** 코드로만 쓰는 조건. 파일로 적지 않으므로 종류는 뜻이 없다. */
	private record Only(Predicate<LootContext> test) implements LootItemCondition {
		@Override
		public LootItemConditionType getType() {
			return LootItemConditions.LOCATION_CHECK;
		}

		@Override
		public boolean test(final LootContext context) {
			return this.test.test(context);
		}
	}
}
