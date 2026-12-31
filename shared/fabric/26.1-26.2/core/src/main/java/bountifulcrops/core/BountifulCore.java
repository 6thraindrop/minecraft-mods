package bountifulcrops.core;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.loot.LootPool;

public class BountifulCore implements ModInitializer {
	public static final String ID = "shared_soil";
	/** 풀을 부술 때 씨앗이 나올 확률. 작물 모드를 몇 개 깔아도 같다. */
	private static final float GRASS_SEED_CHANCE = 0.03F;

	public static final Block TRELLIS = Blocks.register(
		ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(ID, "trellis")),
		TrellisBlock::new,
		BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING).sound(SoundType.WOOD)
	);
	public static final Item TRELLIS_ITEM = registerItem(
		Identifier.fromNamespaceAndPath(ID, "trellis"), p -> new BlockItem(TRELLIS, p.useBlockDescriptionPrefix()), new Item.Properties()
	);

	/** 9x9 안에서 높이가 2칸까지 다른 유리 블록을 온실 지붕으로 만든다. */
	public static final Block GREENHOUSE = Blocks.register(
		ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(ID, "greenhouse")),
		Block::new,
		BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)
	);
	public static final Item GREENHOUSE_ITEM = registerItem(
		Identifier.fromNamespaceAndPath(ID, "greenhouse"),
		p -> new BlockItem(GREENHOUSE, p.useBlockDescriptionPrefix()),
		new Item.Properties().component(DataComponents.LORE, new ItemLore(List.of(
			Component.translatable("tooltip." + ID + ".greenhouse", 2 * Growing.GREENHOUSE_RANGE + 1, 2 * Growing.GREENHOUSE_RANGE + 1, Growing.GREENHOUSE_HEIGHT)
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
			if (CropPack.hasTrellisCrops()) {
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
				table.pool(grassSeeds(registries));
			} else if (Blocks.TALL_GRASS.getLootTable().filter(key::equals).isPresent()) {
				table.pool(grassSeeds(registries, OTHER_HALF_IS_THERE));
			}
		});
	}

	/**
	 * 그 바이옴의 기후에 맞는 씨앗 가운데 하나가 나온다. 바닐라 씨앗처럼 가위로 캐면 나오지 않는다.
	 * 26.1과 26.2는 조건을 나타내는 클래스가 있는 곳이 달라서 데이터 파일의 형식으로 적는다.
	 */
	private static LootPool grassSeeds(final HolderLookup.Provider registries, final String... conditions) {
		String seeds = CropPack.GRASS_SEEDS.stream()
			.map(seed -> """
				{"type":"minecraft:item","name":"%s","conditions":[{"condition":"minecraft:location_check","predicate":{"biomes":"#%s"}}]}"""
				.formatted(BuiltInRegistries.ITEM.getKey(seed.item()), seed.climate().biomes.location()))
			.collect(Collectors.joining(","));
		String pool = """
			{"rolls":1,"entries":[%s],"conditions":[
			{"condition":"minecraft:inverted","term":{"condition":"minecraft:match_tool","predicate":{"items":"minecraft:shears"}}},
			{"condition":"minecraft:random_chance","chance":%s}%s
			]}""".formatted(seeds, GRASS_SEED_CHANCE, String.join("", conditions));
		return LootPool.CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE), JsonParser.parseString(pool)).getOrThrow();
	}

	/** 키 큰 풀은 한 칸을 부수면 나머지 칸도 부서진다. 바닐라 씨앗처럼 먼저 부순 칸에서만 나오게 한다. */
	private static final String OTHER_HALF_IS_THERE = """
		,{"condition":"minecraft:any_of","terms":[
		{"condition":"minecraft:location_check","offsetY":1,"predicate":{"block":{"blocks":"minecraft:tall_grass","state":{"half":"upper"}}}},
		{"condition":"minecraft:location_check","offsetY":-1,"predicate":{"block":{"blocks":"minecraft:tall_grass","state":{"half":"lower"}}}}
		]}""";

	static Item registerItem(final Identifier id, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
		Item item = factory.apply(properties.setId(key));
		if (item instanceof BlockItem blockItem) {
			blockItem.registerBlocks(Item.BY_BLOCK, item);
		}
		return Registry.register(BuiltInRegistries.ITEM, key, item);
	}
}
