package bountifulcrops.core;

import java.util.List;
import java.util.function.Function;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.predicates.BlockPredicate;
import net.minecraft.advancements.predicates.LocationPredicate;
import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.InvertedLootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LocationCheck;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.LootPredicates;

public class BountifulCore implements ModInitializer {
	public static final String ID = "shared_soil";
	/** 풀을 부술 때 씨앗이 나올 확률. 작물 모드를 몇 개 깔아도 같다. */
	private static final float GRASS_SEED_CHANCE = 0.03F;

	public static final Block TRELLIS = Blocks.register(
		ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(ID, "trellis")),
		TrellisBlock::new,
		woodSound(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING))
	);
	public static final Item TRELLIS_ITEM = registerItem(
		Identifier.fromNamespaceAndPath(ID, "trellis"), p -> new BlockItem(TRELLIS, p.useBlockDescriptionPrefix()), new Item.Properties()
	);

	/** 9x9 안에서 높이가 1칸까지 다른 유리 블록을 온실 지붕으로 만든다. */
	public static final Block GREENHOUSE = Blocks.register(
		ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(ID, "greenhouse")),
		Block::new,
		BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)
	);
	public static final Item GREENHOUSE_ITEM = registerItem(
		Identifier.fromNamespaceAndPath(ID, "greenhouse"),
		p -> new BlockItem(GREENHOUSE, p.useBlockDescriptionPrefix()),
		new Item.Properties().component(DataComponents.LORE, new ItemLore(List.of(
			Component.translatable("tooltip." + ID + ".greenhouse", 2 * Growing.GREENHOUSE_RANGE + 1, 2 * Growing.GREENHOUSE_RANGE + 1)
				.withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false))
		)))
	);

	public static final Block WITHERED_CROP = Blocks.register(
		ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(ID, "withered_crop")),
		WitheredCropBlock::new,
		BlockBehaviour.Properties.ofFullCopy(Blocks.DEAD_BUSH).noLootTable()
	);

	@Override
	public void onInitialize() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
			if (CropPack.hasTrellisCrops() || Growing.GREENHOUSE_IS_USEFUL) {
				output.accept(TRELLIS_ITEM);
			}
			if (Growing.GREENHOUSE_IS_USEFUL) {
				output.accept(GREENHOUSE_ITEM);
			}
		});
		VanillaCrops.register();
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

	/** 26.3까지는 블록 소리를 다른 방법으로 넣었다. */
	private static BlockBehaviour.Properties woodSound(final BlockBehaviour.Properties properties) {
		try {
			return properties.sound(BlockSoundSets.WOOD);
		} catch (LinkageError old) {
			try {
				Class<?> type = Class.forName("net.minecraft.world.level.block.SoundType");
				return (BlockBehaviour.Properties)BlockBehaviour.Properties.class.getMethod("sound", type).invoke(properties, type.getField("WOOD").get(null));
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		}
	}

	/** 그 바이옴의 기후에 맞는 씨앗 가운데 하나가 나온다. 바닐라 씨앗처럼 가위로 캐면 나오지 않는다. */
	private static LootPool.Builder grassSeeds(final HolderLookup.Provider registries) {
		HolderGetter<Biome> biomes = registries.lookupOrThrow(Registries.BIOME);
		LootPool.Builder pool = LootPool.lootPool()
			.when(InvertedLootItemCondition.invert(registries.lookupOrThrow(Registries.PREDICATE).getOrThrow(LootPredicates.TOOL_CAN_SHEAR)))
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
		return LocationCheck.checkLocation(LocationPredicate.Builder.location().setBlock(tallGrass), side);
	}

	static Item registerItem(final Identifier id, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		Item item = factory.apply(properties.setId(key));
		if (item instanceof BlockItem blockItem) {
			blockItem.registerBlocks(Item.BY_BLOCK, item);
		}
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}
}
