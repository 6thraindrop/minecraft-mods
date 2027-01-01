package bountifulcrops.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TintedParticleLeavesBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** 작물 모드 하나의 작물을 crops.json에서 읽어 블록, 아이템, 야생 생성을 등록한다. */
public final class CropPack {
	/** 풀을 부술 때 나올 수 있는 씨앗. 설치한 모든 작물 모드의 것을 모은다. */
	static final List<GrassSeed> GRASS_SEEDS = new ArrayList<>();
	static final List<Block> TREE_LEAVES = new ArrayList<>();

	private static boolean trellisCrops;

	/** 지지대에 심는 작물이 하나라도 있는지 알려준다. */
	static boolean hasTrellisCrops() {
		return trellisCrops;
	}

	record GrassSeed(Item item, Climate climate) {
	}

	private final String modId;
	private final List<Item> items = new ArrayList<>();

	private CropPack(final String modId) {
		this.modId = modId;
	}

	public static void register(final String modId) {
		register(modId, pack -> {
		});
	}

	/** 작물 말고 따로 필요한 블록이 있는 모드는 {@code extras}에서 등록한다. */
	public static void register(final String modId, final Consumer<CropPack> extras) {
		CropPack pack = new CropPack(modId);
		pack.load().forEach(pack::register);
		extras.accept(pack);
		Item icon = pack.items.getFirst();
		Registry.register(
			BuiltInRegistries.CREATIVE_MODE_TAB,
			pack.id("crops"),
			FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup." + modId))
				.icon(icon::getDefaultInstance)
				.displayItems((parameters, output) -> pack.items.forEach(output::accept))
				.build()
		);
	}

	private List<CropDefinition> load() {
		Path path = FabricLoader.getInstance().getModContainer(this.modId).orElseThrow().findPath(this.modId + ".crops.json").orElseThrow();
		try (Reader reader = Files.newBufferedReader(path)) {
			List<CropDefinition> crops = new ArrayList<>();
			for (JsonElement element : JsonParser.parseReader(reader).getAsJsonArray()) {
				JsonObject crop = element.getAsJsonObject();
				crops.add(
					new CropDefinition(
						crop.get("id").getAsString(),
						CropDefinition.Kind.valueOf(crop.get("kind").getAsString().toUpperCase(Locale.ROOT)),
						Climate.byName(crop.get("climate").getAsString()),
						crop.getAsJsonArray("seasons").asList().stream().map(season -> Season.byName(season.getAsString())).collect(Collectors.toUnmodifiableSet()),
						crop.get("regrows").getAsBoolean(),
						crop.get("separate_seed").getAsBoolean(),
						crop.get("slowness").getAsFloat(),
						crop.get("nutrition").getAsInt(),
						crop.get("fruit").getAsString(),
						crop.has("logs") ? crop.get("logs").getAsString() : null
					)
				);
			}
			return crops;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private void register(final CropDefinition crop) {
		if (crop.kind() == CropDefinition.Kind.TREE) {
			this.registerTree(crop);
		} else {
			this.registerFieldCrop(crop);
		}
		BiomeModifications.addFeature(
			BiomeSelectors.tag(crop.climate().biomes),
			GenerationStep.Decoration.VEGETAL_DECORATION,
			ResourceKey.create(Registries.PLACED_FEATURE, this.id("wild_" + crop.id()))
		);
	}

	private void registerFieldCrop(final CropDefinition crop) {
		trellisCrops |= crop.kind() == CropDefinition.Kind.TRELLIS;
		Block block = this.block(
			crop.id() + "_crop",
			properties -> switch (crop.kind()) {
				case TRELLIS -> new TrellisCropBlock(crop.needs(), crop.slowness(), properties);
				case WATER -> new WaterCropBlock(crop.needs(), crop.regrows(), crop.slowness(), properties);
				case MUSHROOM -> new MushroomCropBlock(crop.needs(), crop.slowness(), properties);
				default -> new FieldCropBlock(crop.needs(), crop.regrows(), crop.slowness(), properties);
			},
			BlockBehaviour.Properties.ofFullCopy(Blocks.CARROTS)
		);
		boolean inWater = crop.kind() == CropDefinition.Kind.WATER;
		this.block("wild_" + crop.id(), inWater ? WildWaterCropBlock::new : properties -> new WildCropBlock(crop.climate(), properties), BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY));

		boolean isMushroom = crop.kind() == CropDefinition.Kind.MUSHROOM;
		Item planted;
		if (crop.separateSeed()) {
			this.item(crop.id(), p -> new ProduceItem(crop, p), produce(crop));
			planted = this.item(
				crop.id() + (isMushroom ? "_spawn" : "_seeds"), p -> new SeedItem(crop, block, p.useItemDescriptionPrefix()), new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW)
			);
		} else {
			planted = this.item(crop.id(), p -> new SeedItem(crop, block, p.useItemDescriptionPrefix()), produce(crop));
		}
		if (!isMushroom) {
			GRASS_SEEDS.add(new GrassSeed(planted, crop.climate()));
		}
	}

	private void registerTree(final CropDefinition crop) {
		if (crop.fruit().equals(this.id(crop.id()).toString())) {
			this.item(crop.id(), p -> new ProduceItem(crop, p), produce(crop));
		}
		ResourceKey<Feature> tree = ResourceKey.create(Registries.FEATURE, this.id(crop.id() + "_tree"));
		TreeGrower grower = grower(tree);
		Block sapling = this.block(
			crop.id() + "_sapling",
			properties -> new ClimateSaplingBlock(crop.saplingNeeds(), grower, properties),
			BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING)
		);
		Block leaves = this.block(
			crop.id() + "_leaves",
			properties -> new TintedParticleLeavesBlock(FruitLeavesBlock.FALLING_LEAVES, properties),
			BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)
		);
		Block fruit = this.block(
			crop.id() + "_fruit",
			properties -> new HangingFruitBlock(crop.needs(), () -> BuiltInRegistries.ITEM.getValue(Identifier.parse(crop.fruit())), properties),
			BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH)
		);
		Block fruitLeaves = this.block(
			crop.id() + "_fruit_leaves",
			properties -> new FruitLeavesBlock((HangingFruitBlock)fruit, crop.logTag(), properties),
			BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES)
		);
		TREE_LEAVES.addAll(List.of(leaves, fruitLeaves));
		this.item(
			crop.id() + "_sapling",
			p -> new SeedItem(crop, sapling, p.useBlockDescriptionPrefix()),
			new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW)
		);
		this.blockItem(leaves);
		this.blockItem(fruitLeaves);
	}

	/** 26.3까지는 나무마다 이름도 붙여야 했다. */
	private static TreeGrower grower(final ResourceKey<Feature> tree) {
		try {
			return new TreeGrower(WeightedList.of(tree), WeightedList.of(), WeightedList.of(), tree);
		} catch (NoSuchMethodError old) {
			try {
				return TreeGrower.class.getConstructor(String.class, WeightedList.class, WeightedList.class, WeightedList.class, ResourceKey.class)
					.newInstance(tree.identifier().toString(), WeightedList.of(tree), WeightedList.of(), WeightedList.of(), tree);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		}
	}

	private static Item.Properties produce(final CropDefinition crop) {
		Item.Properties properties = new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_MEDIUM);
		return crop.nutrition() == 0
			? properties
			: properties.food(new FoodProperties.Builder().nutrition(crop.nutrition()).saturationModifier(0.3F).build());
	}

	private Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(this.modId, path);
	}

	public Block blockWithItem(final String path, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		Block block = this.block(path, factory, properties);
		this.blockItem(block);
		return block;
	}

	private Block block(final String path, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		return Blocks.register(ResourceKey.create(Registries.BLOCK, this.id(path)), factory, properties);
	}

	private Item item(final String path, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		Item item = BountifulCore.registerItem(this.id(path), factory, properties);
		this.items.add(item);
		return item;
	}

	private void blockItem(final Block block) {
		this.item(
			BuiltInRegistries.BLOCK.getKey(block).getPath(),
			p -> new BlockItem(block, p.useBlockDescriptionPrefix()),
			new Item.Properties().compostable(ContextIntProviders.COMPOSTABLE_LOW)
		);
	}
}
