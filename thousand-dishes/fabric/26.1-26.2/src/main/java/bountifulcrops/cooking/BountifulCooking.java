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
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.fabricmc.fabric.api.registry.CompostableRegistry;
import net.fabricmc.fabric.api.registry.FuelValueEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.item.crafting.Ingredient;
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

	public static final RecipeType<CookingRecipe> COOKING = Registry.register(BuiltInRegistries.RECIPE_TYPE, id("cooking"), new RecipeType<CookingRecipe>() {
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
		BuiltInRegistries.BLOCK_ENTITY_TYPE, id("hand_tool"), new BlockEntityType<>(HandToolBlockEntity::new, blocks(false))
	);
	public static final BlockEntityType<MachineBlockEntity> MACHINE_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, id("machine"), new BlockEntityType<>(MachineBlockEntity::new, blocks(true))
	);

	public static final Block ROCK_SALT = block("rock_salt", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE));
	/** 소금 9개를 뭉친 것. 암염 광맥의 가운데에서도 나온다. */
	public static final Block SALT_BLOCK = block("salt_block", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE));
	public static final Block SALT_PAN = block("salt_pan", SaltPanBlock::new, wood().randomTicks().noOcclusion().pushReaction(PushReaction.BLOCK));
	public static final Block SPROUT_POT = block(
		"sprout_pot", SproutPotBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DECORATED_POT).strength(0.8F).randomTicks().noOcclusion().pushReaction(PushReaction.BLOCK)
	);
	/** 아이템은 심을 수 없는 재료라서 따로 있다. */
	public static final Block BAMBOO_SHOOT = Blocks.register(
		ResourceKey.create(Registries.BLOCK, id("bamboo_shoot")), BambooShootBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.BAMBOO_SAPLING)
	);

	public static final Item BUTCHER_KNIFE = item("butcher_knife", lore(new Item.Properties().sword(ToolMaterial.IRON, 2.0F, -2.2F), "butcher_knife"));
	public static final Item KITCHEN_KNIFE = item("kitchen_knife", new Item.Properties().durability(250));
	public static final Item COOKBOOK = item("cookbook", properties -> new CookbookItem(properties.stacksTo(1)), new Item.Properties());
	public static final Item BURNT_FOOD = item("burnt_food", spoiled());
	public static final Item STRANGE_FOOD = item("strange_food", spoiled());
	/** 튀김기에서 다 쓴 기름. 석탄의 반만큼 타는 연료다. */
	/** 폐식용유가 타는 시간. 매다는 표지판과 같다. */
	private static final int USED_OIL_TIME = 800;
	public static final Item USED_OIL = item("used_oil", lore(new Item.Properties(), "used_oil"));
	/** 요리.csv의 중간 재료와 요리. 만들 수 없는 것도 들어 있다. */
	public static final Map<Food, Item> FOODS = new LinkedHashMap<>();

	static {
		Food.loadAll().forEach(food -> FOODS.put(food, item(food.id(), food.properties())));
	}

	private static final Set<Item> UNAVAILABLE = FOODS.entrySet().stream().filter(entry -> !entry.getKey().isAvailable()).map(Map.Entry::getValue).collect(Collectors.toUnmodifiableSet());

	/** 이 재료로 보여 줄 아이템들. 깔린 모드로 만들 수 없는 것은 뺀다. 이미 가지고 있다면 넣을 수는 있다. */
	public static List<Item> shown(final Ingredient ingredient) {
		return ingredient.items().map(Holder::value).filter(item -> !UNAVAILABLE.contains(item)).toList();
	}

	/** 요리 도구로 만들지 않고 캐거나 길러서 얻는 재료: 고기 부위, 암염 조각, 죽순. */
	public static final List<Item> GATHERED = Food.loadList("gathered", Codec.STRING).stream().map(name -> item(name, new Item.Properties())).toList();

	/** 시루에서 기르는 것. 곡물 모드나 채소 모드의 작물이 있어야 얻는다. */
	public static final List<Item> SPROUTS = Stream.of("soybean_sprouts", "mung_bean_sprouts", "barley_malt", "daikon_sprouts", "buckwheat_sprouts")
		.map(name -> item(name, new Item.Properties()))
		.toList();

	@Override
	public void onInitialize() {
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("cooking"), CookingRecipe.SERIALIZER);
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id("removed"), RemovedRecipe.SERIALIZER);
		FuelValueEvents.BUILD.register((builder, context) -> builder.add(USED_OIL, USED_OIL_TIME));
		SPROUTS.forEach(item -> CompostableRegistry.INSTANCE.add(item, 0.65F));
		CompostableRegistry.INSTANCE.add(BURNT_FOOD, 0.3F);
		CompostableRegistry.INSTANCE.add(STRANGE_FOOD, 0.3F);
		// 26.3부터는 게임에 있는 지형이다
		Registry.register(BuiltInRegistries.FEATURE, id("sequence"), new SequenceFeature());
		Cook.register();
		Butchering.register();
		BiomeModifications.addFeature(
			BiomeSelectors.tag(BiomeTags.IS_OCEAN), GenerationStep.Decoration.UNDERGROUND_ORES, ResourceKey.create(Registries.PLACED_FEATURE, id("rock_salt"))
		);
		ServerLifecycleEvents.SERVER_STARTING.register(Restaurants::addTo);
		// 게임은 조리법을 클라이언트에 보내지 않으므로 요리책이 읽을 수 있게 보낸다
		RecipeSynchronization.synchronizeRecipeSerializer(CookingRecipe.SERIALIZER);
		PayloadTypeRegistry.serverboundPlay().register(FillPayload.TYPE, FillPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(FillPayload.TYPE, (payload, context) -> {
			ServerPlayer player = context.player();
			if (player.containerMenu instanceof MachineMenu menu && menu.containerId == payload.containerId() && !player.isSpectator() && menu.stillValid(player)) {
				menu.fill(player, payload.recipe(), payload.many());
			}
		});
		Registry.register(
			BuiltInRegistries.CREATIVE_MODE_TAB,
			id("cooking"),
			FabricCreativeModeTab.builder()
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

	public static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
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

	/** 탄 음식과 이상한 음식. 조금 배부르지만 배탈이 날 수 있다. */
	private static Item.Properties spoiled() {
		Consumable upset = Consumables.defaultFood()
			.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(MobEffects.HUNGER, 300), 0.3F))
			.build();
		return new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build(), upset);
	}

	private static Set<Block> blocks(final boolean hasScreen) {
		List<Block> blocks = new ArrayList<>();
		TOOLS.forEach((tool, block) -> {
			if (tool.hasScreen == hasScreen) {
				blocks.add(block);
			}
		});
		return Set.copyOf(blocks);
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
		Block block = Blocks.register(ResourceKey.create(Registries.BLOCK, id(name)), settings -> factory.apply(tool, settings), properties);
		TOOLS.put(tool, block);

		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
		Item.Properties item = new Item.Properties().setId(key).useBlockDescriptionPrefix();
		String tooltip = switch (tool) {
			case CUTTING_BOARD, FRYING_PAN, OVEN, FRYER -> name;
			case COOKING_POT, STEAMER -> "needs_fire";
			default -> null;
		};
		if (tooltip != null) {
			lore(item, tooltip, numbers);
		}
		BlockItem blockItem = new BlockItem(block, item);
		blockItem.registerBlocks(Item.BY_BLOCK, blockItem);
		Registry.register(BuiltInRegistries.ITEM, key, blockItem);

		if (tool.hasScreen) {
			MENUS.put(tool, Registry.register(
				BuiltInRegistries.MENU, id(name), new MenuType<>((containerId, inventory) -> new MachineMenu(tool, containerId, inventory), FeatureFlags.VANILLA_SET)
			));
		}
	}

	private static Item.Properties lore(final Item.Properties properties, final String name, final Object... numbers) {
		return properties.component(DataComponents.LORE, new ItemLore(List.of(
			Component.translatable("tooltip." + ID + "." + name, numbers).withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false))
		)));
	}

	/** 요리 도구가 아닌 블록과 그 아이템. 암염과 소금 블록은 설명이 없다. */
	private static Block block(final String name, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties) {
		Block block = Blocks.register(ResourceKey.create(Registries.BLOCK, id(name)), factory, properties);
		Item.Properties settings = new Item.Properties().useBlockDescriptionPrefix();
		item(name, p -> {
			BlockItem blockItem = new BlockItem(block, p);
			blockItem.registerBlocks(Item.BY_BLOCK, blockItem);
			return blockItem;
		}, name.equals("rock_salt") || name.equals("salt_block") ? settings : lore(settings, name));
		return block;
	}

	private static Item item(final String name, final Item.Properties properties) {
		return item(name, Item::new, properties);
	}

	private static Item item(final String name, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
		return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}
}
