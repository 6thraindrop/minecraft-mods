package bountifulcrops.core;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.advancements.criterion.BlockPredicate;
import net.minecraft.advancements.criterion.ItemPredicate;
import net.minecraft.advancements.criterion.LocationPredicate;
import net.minecraft.advancements.criterion.StatePropertiesPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.InvertedLootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LocationCheck;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;

/** 풀을 부수면 그 바이옴에 맞는 작물의 씨앗이 나오게 한다. */
final class GrassSeedDrops {
	/** 풀을 부술 때 씨앗이 나올 확률. 작물 모드를 몇 개 깔아도 같다. */
	private static final float GRASS_SEED_CHANCE = 0.03F;

	private GrassSeedDrops() {
	}

	static void register() {
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (!source.isBuiltin() || CropPack.GRASS_SEEDS.isEmpty()) {
				return;
			}
			if (Blocks.SHORT_GRASS.getLootTable().filter(key::equals).isPresent()) {
				table.withPool(grassSeeds(registries));
			} else if (Blocks.TALL_GRASS.getLootTable().filter(key::equals).isPresent()) {
				table.withPool(grassSeeds(registries).when(otherHalfIsThere(registries)));
			}
		});
	}

	/** 그 바이옴의 기후에 맞는 씨앗 가운데 하나가 나온다. 바닐라 씨앗처럼 가위로 캐면 나오지 않는다. */
	private static LootPool.Builder grassSeeds(final HolderLookup.Provider registries) {
		HolderGetter<Biome> biomes = registries.lookupOrThrow(Registries.BIOME);
		LootPool.Builder pool = LootPool.lootPool()
			.when(InvertedLootItemCondition.invert(MatchTool.toolMatches(ItemPredicate.Builder.item().of(registries.lookupOrThrow(Registries.ITEM), Items.SHEARS))))
			.when(LootItemRandomChanceCondition.randomChance(GRASS_SEED_CHANCE));
		for (CropPack.GrassSeed seed : CropPack.GRASS_SEEDS) {
			LocationPredicate.Builder inClimate = LocationPredicate.Builder.location().setBiomes(biomes.getOrThrow(seed.climate().biomes));
			pool.add(LootItem.lootTableItem(seed.item()).when(LocationCheck.checkLocation(inClimate)));
		}
		return pool;
	}

	/** 키 큰 풀은 한 칸을 부수면 나머지 칸도 부서진다. 바닐라 씨앗처럼 먼저 부순 칸에서만 나오게 한다. */
	private static LootItemCondition.Builder otherHalfIsThere(final HolderLookup.Provider registries) {
		HolderGetter<Block> blocks = registries.lookupOrThrow(Registries.BLOCK);
		return AnyOfCondition.anyOf(tallGrassAt(blocks, DoubleBlockHalf.UPPER, Direction.UP), tallGrassAt(blocks, DoubleBlockHalf.LOWER, Direction.DOWN));
	}

	private static LootItemCondition.Builder tallGrassAt(final HolderGetter<Block> blocks, final DoubleBlockHalf half, final Direction side) {
		BlockPredicate.Builder tallGrass = BlockPredicate.Builder.block()
			.of(blocks, Blocks.TALL_GRASS)
			.setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(DoublePlantBlock.HALF, half));
		return LocationCheck.checkLocation(LocationPredicate.Builder.location().setBlock(tallGrass), BlockPos.ZERO.relative(side));
	}
}
