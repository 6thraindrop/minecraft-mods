package bountifulcrops.cooking;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** 요리 도구, 중간 재료와 요리, 조리법 종류를 등록한다. */
public class BountifulCooking implements ModInitializer {
	public static final String ID = "thousand_dishes";
	/** 도구에 넣을 수 있는 재료. 켜 둔 작물 모드의 작물도 들어간다. */
	public static final TagKey<Item> INGREDIENTS = TagKey.create(Registries.ITEM, id("ingredients"));
	/** 튀김기에 붓는 기름. */
	public static final TagKey<Item> FRYING_OILS = TagKey.create(Registries.ITEM, id("frying_oils"));
	/** 도마에서 쓰는 칼. */
	public static final TagKey<Item> KNIVES = TagKey.create(Registries.ITEM, id("knives"));

	public static final RecipeType<KitchenRecipe> COOKING = Registry.register(BuiltInRegistries.RECIPE_TYPE, id("cooking"), new RecipeType<KitchenRecipe>() {
		@Override
		public String toString() {
			return ID + ":cooking";
		}
	});

	public static final Map<Tool, Block> TOOLS = new EnumMap<>(Tool.class);
	public static final Map<Tool, MenuType<MachineMenu>> MENUS = new EnumMap<>(Tool.class);

	static {
		tool(Tool.CUTTING_BOARD, 14, 1, wood(), HandToolBlockEntity.CUTS);
		tool(Tool.FRYING_PAN, 10, 3, metal());
		tool(Tool.MORTAR, 10, 8, stone());
		tool(Tool.COOKING_POT, 12, 12, metal());
		tool(Tool.STEAMER, 14, 12, wood());
		tool(Tool.OVEN, 16, 16, stone());
		tool(Tool.DRINK_STATION, 16, 11, wood());
		tool(Tool.FERMENTER, 12, 15, stone());
		tool(Tool.OIL_PRESS, 14, 16, wood());
		tool(Tool.FRYER, 14, 10, metal(), MachineBlockEntity.FRIES);
	}

	public static final BlockEntityType<HandToolBlockEntity> HAND_TOOL_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, id("hand_tool"), FabricBlockEntityTypeBuilder.create(HandToolBlockEntity::new, blocks(false)).build()
	);
	public static final BlockEntityType<MachineBlockEntity> MACHINE_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, id("machine"), FabricBlockEntityTypeBuilder.create(MachineBlockEntity::new, blocks(true)).build()
	);

	public static final Block ROCK_SALT = block("rock_salt", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE));
	/** 소금 9개를 뭉친 것. 암염 광맥의 가운데에서도 나온다. */
	public static final Block SALT_BLOCK = block("salt_block", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE));
	public static final Block SALT_PAN = block("salt_pan", SaltPanBlock::new, wood().randomTicks().noOcclusion().pushReaction(PushReaction.BLOCK));
	public static final Block SPROUT_POT = block(
		"sprout_pot", SproutPotBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DECORATED_POT).strength(0.8F).randomTicks().noOcclusion().pushReaction(PushReaction.BLOCK)
	);
	/** 아이템은 심을 수 없는 재료라서 따로 있다. */
	public static final Block BAMBOO_SHOOT = Game.block(id("bamboo_shoot"), BambooShootBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.BAMBOO_SAPLING));

	public static final Item BUTCHER_KNIFE = Game.item(id("butcher_knife"), Game::butcherKnife, new Item.Properties(), lore("butcher_knife"));
	public static final Item KITCHEN_KNIFE = item("kitchen_knife", new Item.Properties().durability(250));
	public static final Item COOKBOOK = Game.item(id("cookbook"), CookbookItem::new, new Item.Properties().stacksTo(1), List.of());
	public static final Item BURNT_FOOD = Game.item(id("burnt_food"), Meals::spoiled, new Item.Properties(), List.of());
	public static final Item STRANGE_FOOD = Game.item(id("strange_food"), Meals::spoiled, new Item.Properties(), List.of());
	/** 튀김기에서 다 쓴 기름. 석탄의 반만큼 타는 연료다. */
	public static final Item USED_OIL = Game.item(id("used_oil"), Item::new, new Item.Properties(), lore("used_oil"));
	/** 요리.csv의 중간 재료와 요리. 만들 수 없는 것도 들어 있다. */
	public static final Map<Food, Item> FOODS = new LinkedHashMap<>();

	static {
		Food.loadAll().forEach(food -> FOODS.put(food, Game.item(id(food.id()), properties -> food.isDish() ? Meals.dish(properties, food) : new Item(properties), new Item.Properties(), food.tooltip())));
	}

	private static final Set<Item> UNAVAILABLE = FOODS.entrySet().stream().filter(entry -> !entry.getKey().isAvailable()).map(Map.Entry::getValue).collect(Collectors.toUnmodifiableSet());

	/** 이 재료로 보여 줄 아이템들. 깔린 모드로 만들 수 없는 것은 뺀다. 이미 가지고 있다면 넣을 수는 있다. */
	public static List<Item> shown(final Material ingredient) {
		return ingredient.all().filter(item -> !UNAVAILABLE.contains(item)).toList();
	}

	/** 요리 도구로 만들지 않고 캐거나 길러서 얻는 재료: 고기 부위, 암염 조각, 죽순. */
	public static final List<Item> GATHERED = Food.loadList("gathered", Codec.STRING).stream().map(name -> item(name, new Item.Properties())).toList();

	/** 시루에서 기르는 것. 곡물 모드나 채소 모드의 작물이 있어야 얻는다. */
	public static final List<Item> SPROUTS = Stream.of("soybean_sprouts", "mung_bean_sprouts", "barley_malt", "daikon_sprouts", "buckwheat_sprouts")
		.map(name -> item(name, new Item.Properties()))
		.toList();

	@Override
	public void onInitialize() {
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("cooking"), KitchenRecipe.COOKING);
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("removed"), KitchenRecipe.REMOVED);
		Registry.register(BuiltInRegistries.FEATURE, id("sequence"), new SequenceFeature());
		Cook.register();
		Butchering.register();
		BiomeModifications.addFeature(
			BiomeSelectors.tag(BiomeTags.IS_OCEAN), GenerationStep.Decoration.UNDERGROUND_ORES, ResourceKey.create(Registries.PLACED_FEATURE, id("rock_salt"))
		);
		ServerLifecycleEvents.SERVER_STARTING.register(Restaurants::addTo);
		Game.shareRecipes();
		FillPayload.register();
		Game.fuel(USED_OIL, 800);
		SPROUTS.forEach(sprout -> CompostingChanceRegistry.INSTANCE.add(sprout, 0.65F));
		CompostingChanceRegistry.INSTANCE.add(BURNT_FOOD, 0.3F);
		CompostingChanceRegistry.INSTANCE.add(STRANGE_FOOD, 0.3F);
		Registry.register(
			BuiltInRegistries.CREATIVE_MODE_TAB,
			id("cooking"),
			FabricItemGroup.builder()
				.title(Component.translatable("itemGroup." + ID))
				.icon(() -> TOOLS.get(Tool.COOKING_POT).asItem().getDefaultInstance())
				.displayItems((parameters, output) -> {
					TOOLS.values().forEach(output::accept);
					output.accept(KITCHEN_KNIFE);
					output.accept(BUTCHER_KNIFE);
					output.accept(COOKBOOK);
					output.accept(SALT_PAN);
					output.accept(ROCK_SALT);
					output.accept(SALT_BLOCK);
					GATHERED.forEach(output::accept);
					boolean grains = FabricLoader.getInstance().isModLoaded("gain_grains");
					if (grains || FabricLoader.getInstance().isModLoaded("garden_patch")) {
						output.accept(SPROUT_POT);
						// 무순만 채소 모드의 씨앗으로 기른다
						SPROUTS.stream().filter(sprout -> FabricLoader.getInstance().isModLoaded(BuiltInRegistries.ITEM.getKey(sprout).equals(id("daikon_sprouts")) ? "garden_patch" : "gain_grains")).forEach(output::accept);
					}
					FOODS.forEach((food, item) -> {
						if (food.isAvailable()) {
							output.accept(item);
						}
					});
					output.accept(USED_OIL);
					output.accept(BURNT_FOOD);
					output.accept(STRANGE_FOOD);
				})
				.build()
		);
	}

	public static ResourceLocation id(final String path) {
		return ResourceLocation.fromNamespaceAndPath(ID, path);
	}

	/** 목록 파일로 등록한 재료나 요리의 아이템. */
	static Item ingredient(final String name) {
		return BuiltInRegistries.ITEM.getValue(id(name));
	}

	private static BlockBehaviour.Properties wood() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F).sound(SoundType.WOOD);
	}

	private static BlockBehaviour.Properties metal() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5F, 6.0F).sound(SoundType.COPPER);
	}

	private static BlockBehaviour.Properties stone() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0F, 6.0F).sound(SoundType.STONE);
	}

	private static Block[] blocks(final boolean hasScreen) {
		List<Block> blocks = new ArrayList<>();
		TOOLS.forEach((tool, block) -> {
			if (tool.hasScreen == hasScreen) {
				blocks.add(block);
			}
		});
		return blocks.toArray(Block[]::new);
	}

	private static void tool(final Tool tool, final double width, final double height, final BlockBehaviour.Properties properties, final Object... numbers) {
		String name = tool.getSerializedName();
		properties.pushReaction(PushReaction.BLOCK);
		if (tool == Tool.OVEN) {
			properties.lightLevel(state -> state.getValue(KitchenBlock.LIT) ? 13 : 0);
		} else {
			properties.noOcclusion();
		}
		BiFunction<Tool, BlockBehaviour.Properties, Block> factory = tool.hasScreen
			? (which, settings) -> new MachineBlock(which, width, height, settings)
			: (which, settings) -> new HandToolBlock(which, width, height, settings);
		Block block = Game.block(id(name), settings -> factory.apply(tool, settings), properties);
		TOOLS.put(tool, block);
		String tooltip = switch (tool) {
			case CUTTING_BOARD, FRYING_PAN, OVEN, FRYER -> name;
			case COOKING_POT, STEAMER -> "needs_fire";
			default -> null;
		};
		Game.blockItem(id(name), block, tooltip == null ? List.of() : lore(tooltip, numbers));
		if (tool.hasScreen) {
			MENUS.put(tool, Registry.register(
				BuiltInRegistries.MENU, id(name), new MenuType<>((containerId, inventory) -> new MachineMenu(tool, containerId, inventory), FeatureFlags.VANILLA_SET)
			));
		}
	}

	/** 아이템의 회색 설명 한 줄. */
	private static List<Component> lore(final String name, final Object... numbers) {
		return List.of(Component.translatable("tooltip." + ID + "." + name, numbers).withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false)));
	}

	/** 요리 도구가 아닌 블록과 그 아이템. 암염과 소금 블록은 설명이 없다. */
	private static Block block(final String name, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		Block block = Game.block(id(name), factory, properties);
		Game.blockItem(id(name), block, name.equals("rock_salt") || name.equals("salt_block") ? List.of() : lore(name));
		return block;
	}

	private static Item item(final String name, final Item.Properties properties) {
		return Game.item(id(name), Item::new, properties, List.of());
	}
}
