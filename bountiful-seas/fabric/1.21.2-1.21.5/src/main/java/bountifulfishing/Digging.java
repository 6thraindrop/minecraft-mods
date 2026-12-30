package bountifulfishing;

import java.util.List;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.DynamicLoot;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;

/** 삽으로 파서 얻는 지렁이와 해산물. */
final class Digging {
	/** 삽으로 파면 지렁이가 나오는 블록. */
	private static final List<Block> WORMY = List.of(Blocks.DIRT, Blocks.GRASS_BLOCK);
	private static final float EARTHWORM_CHANCE = 0.05F;
	/** 물속에서 삽으로 파면 조개나 성게 같은 해산물이 나오는 블록. */
	private static final List<Block> SEABED = List.of(Blocks.SAND, Blocks.GRAVEL, Blocks.CLAY, Blocks.MUD);
	private static final float SHELLFISH_CHANCE = 0.03F;

	private Digging() {
	}

	static void register() {
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (source.isBuiltin() && drops(WORMY, key)) {
				table.withPool(dugWithShovel(registries, EARTHWORM_CHANCE).add(LootItem.lootTableItem(Bait.EARTHWORM.item)));
			} else if (source.isBuiltin() && drops(SEABED, key)) {
				table.withPool(dugWithShovel(registries, SHELLFISH_CHANCE).add(DynamicLoot.dynamicEntry(LocalCatch.SHELLFISH)));
			}
		});
	}

	private static boolean drops(final List<Block> blocks, final ResourceKey<LootTable> table) {
		return blocks.stream().anyMatch(block -> block.getLootTable().filter(table::equals).isPresent());
	}

	private static LootPool.Builder dugWithShovel(final HolderLookup.Provider registries, final float chance) {
		ItemPredicate.Builder shovel = ItemPredicate.Builder.item().of(registries.lookupOrThrow(Registries.ITEM), ItemTags.SHOVELS);
		return LootPool.lootPool().when(MatchTool.toolMatches(shovel)).when(LootItemRandomChanceCondition.randomChance(chance));
	}
}
