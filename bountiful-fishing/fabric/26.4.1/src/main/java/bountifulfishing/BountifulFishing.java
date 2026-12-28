package bountifulfishing;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;

public class BountifulFishing implements ModInitializer {
	public static final String ID = "bountiful_fishing";
	/** 삽으로 파면 지렁이가 나오는 블록. */
	private static final List<Block> WORMY = List.of(Blocks.DIRT, Blocks.GRASS_BLOCK);
	private static final float EARTHWORM_CHANCE = 0.05F;
	/** 물속에서 삽으로 파면 조개나 성게 같은 해산물이 나오는 블록. */
	private static final List<Block> SEABED = List.of(Blocks.SAND, Blocks.GRAVEL, Blocks.CLAY, Blocks.MUD);
	private static final float SHELLFISH_CHANCE = 0.03F;

	public static final Item IRON_FISHING_ROD = registerItem(
		id("iron_fishing_rod"), p -> new BetterRodItem(2, p), new Item.Properties().durability(128).enchantable(1).repairable(Items.IRON_INGOT)
	);
	public static final Item DIAMOND_FISHING_ROD = registerItem(
		id("diamond_fishing_rod"), p -> new BetterRodItem(3, p), new Item.Properties().durability(256).enchantable(1).repairable(Items.DIAMOND)
	);

	public static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
	}

	static Item registerItem(final Identifier id, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	/** tools/generate.py가 만든 목록 {@code bountiful_fishing.<name>.json}을 읽는다. */
	static JsonArray readList(final String name) {
		Path path = FabricLoader.getInstance().getModContainer(ID).orElseThrow().findPath(ID + "." + name + ".json").orElseThrow();
		try (Reader reader = Files.newBufferedReader(path)) {
			return JsonParser.parseReader(reader).getAsJsonArray();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static boolean drops(final List<Block> blocks, final ResourceKey<LootTable> table) {
		return blocks.stream().anyMatch(block -> block.getLootTable().filter(table::equals).isPresent());
	}

	private static LootPool.Builder dugWithShovel(final HolderLookup.Provider registries, final float chance) {
		ItemPredicate.Builder shovel = ItemPredicate.Builder.item().of(registries.lookupOrThrow(Registries.ITEM), ItemTags.SHOVELS);
		return LootPool.lootPool().when(MatchTool.toolMatches(shovel)).when(LootItemRandomChanceCondition.randomChance(chance));
	}

	@Override
	public void onInitialize() {
		Fish.init();
		TrapContent.init();
		Seaweed.init();
		SeaweedFarm.init();
		NetContent.init();
		LootTableEvents.MODIFY.register((key, table, source, registries) -> {
			if (source.isBuiltin() && drops(WORMY, key)) {
				table.withPool(dugWithShovel(registries, EARTHWORM_CHANCE).add(LootItem.lootTableItem(Bait.EARTHWORM.item)));
			} else if (source.isBuiltin() && drops(SEABED, key)) {
				table.withPool(dugWithShovel(registries, SHELLFISH_CHANCE).add(new LocalShellfishEntry.Builder()));
			}
		});
		Registry.register(BuiltInRegistries.LOOT_POOL_ENTRY_TYPE, id("local_fish"), LocalFishEntry.CODEC);
		Registry.register(BuiltInRegistries.LOOT_POOL_ENTRY_TYPE, id("local_shellfish"), LocalShellfishEntry.CODEC);
		Registry.register(
			BuiltInRegistries.CREATIVE_MODE_TAB,
			id("fishing"),
			FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup." + ID))
				.icon(Fish.ALL.getFirst().item()::getDefaultInstance)
				.displayItems((parameters, output) -> {
					output.accept(IRON_FISHING_ROD);
					output.accept(DIAMOND_FISHING_ROD);
					output.accept(TrapContent.ITEM);
					NetContent.TOOLS.forEach(output::accept);
					for (SeaweedFarm farm : SeaweedFarm.values()) {
						output.accept(farm.item);
					}
					for (Bait bait : Bait.values()) {
						output.accept(bait.item);
					}
					Fish.ALL.forEach(fish -> output.accept(fish.item()));
					output.accept(NetContent.FLYING_FISH_ROE);
					Fish.ALL.stream().map(Fish::cooked).filter(Objects::nonNull).forEach(output::accept);
					Seaweed.ALL.forEach(seaweed -> output.accept(seaweed.item()));
					output.accept(Items.KELP);
					Seaweed.ALL.forEach(seaweed -> output.accept(seaweed.dried()));
					output.accept(Items.DRIED_KELP);
					output.accept(Seaweed.AGAR_JELLY);
				})
				.build()
		);
	}
}
