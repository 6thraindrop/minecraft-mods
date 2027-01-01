package bountifulcrops.cooking;

import io.netty.buffer.Unpooled;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 요리 도구 10가지, 조리법, 고급 요리와 술의 효과, 재료를 얻는 방법을 확인한다. */
public class CookingRulesTest {
	private static final BlockPos TOOL = new BlockPos(3, 2, 3);
	private static final int RESULT = MachineBlockEntity.RESULT;
	private static final int FUEL = MachineBlockEntity.FUEL;

	// ---- 조리법 ----

	@GameTest
	public void everyFoodHasItsOwnRecipe(final GameTestHelper test) {
		List<CookingRecipe> recipes = test.getLevel().recipeAccess().getRecipes().stream()
			.filter(holder -> holder.id().identifier().getNamespace().equals(BountifulCooking.ID))
			.map(RecipeHolder::value).filter(CookingRecipe.class::isInstance).map(CookingRecipe.class::cast).toList();
		expect(test, BountifulCooking.FOODS.size() == 1183 + 73, "요리 1183가지와 중간 재료 73가지가 있어야 한다: " + BountifulCooking.FOODS.size());
		FabricLoader loader = FabricLoader.getInstance();
		BountifulCooking.FOODS.forEach((food, item) -> {
			expect(test, recipes.stream().filter(recipe -> recipe.result().typeHolder().value() == item).count() == (food.isAvailable() ? 1 : 0),
				item + "의 조리법은 재료를 구할 수 있을 때만 하나여야 한다");
		});
		long shown = BountifulCooking.FOODS.keySet().stream().filter(food -> food.isDish() && food.isAvailable()).count();
		expect(test, shown == (loader.isModLoaded("bountiful_seas") ? 1183 : 882), "깔린 모드로 만들 수 있는 요리의 수가 규칙 문서와 다르다: " + shown);
		long materials = BountifulCooking.FOODS.keySet().stream().filter(food -> !food.isDish() && food.isAvailable()).count();
		expect(test, materials == (loader.isModLoaded("bountiful_seas") ? 73 : 68), "깔린 모드로 만들 수 있는 중간 재료의 수가 규칙 문서와 다르다: " + materials);
		// 대신 쓸 재료가 마땅하지 않은 것은 낚시 모드가 있을 때만 켜진다
		boolean fishing = loader.isModLoaded("bountiful_seas");
		for (String id : List.of("salted_shrimp", "xo_sauce", "anchovy_broth", "shrimp_paste")) {
			expect(test, BountifulCooking.FOODS.keySet().stream().filter(food -> food.id().equals(id)).allMatch(food -> food.isAvailable() == fishing), id + "은(는) 낚시 모드가 있을 때만 켜져야 한다");
		}
		// 굴이 없으면 버섯으로 굴소스를, 앤초비가 없으면 생선 액젓으로 우스터소스를 만든다
		usesInstead(test, recipes, "oyster_sauce", Items.BROWN_MUSHROOM, !fishing);
		usesInstead(test, recipes, "worcestershire_sauce", Items.APPLE, !fishing);
		// 원래 재료를 구할 수 있으면 대체 재료는 쓰지 않는다
		usesInstead(test, recipes, "ketchup", Items.BEETROOT, false);
		usesInstead(test, recipes, "tsuyu", Items.DRIED_KELP, false);
		for (CookingRecipe recipe : recipes) {
			expect(test, recipe.ingredients().stream().noneMatch(ingredient -> BountifulCooking.shown(ingredient).isEmpty()), recipe.result() + "에 구할 수 없는 재료가 있다");
			// 재료마다 보기 아이템을 하나씩 넣으면 다른 요리가 아니라 바로 그 요리가 나와야 한다
			List<ItemStack> stacks = recipe.ingredients().stream().map(ingredient -> new ItemStack(ingredient.items().findFirst().orElseThrow())).toList();
			expect(test, stacks.stream().allMatch(stack -> stack.is(BountifulCooking.INGREDIENTS)), recipe.result() + "의 재료를 도구가 받지 않는다");
			Optional<RecipeHolder<CookingRecipe>> found = CookingRecipe.find(test.getLevel(), CookingRecipe.Input.of(recipe.tool(), stacks.reversed()));
			expect(test, found.isPresent() && found.get().value() == recipe, recipe.result() + "의 재료로 다른 요리가 나온다");
		}
		test.succeed();
	}

	private static void usesInstead(final GameTestHelper test, final List<CookingRecipe> recipes, final String id, final Item substitute, final boolean expected) {
		List<CookingRecipe> found = recipes.stream().filter(recipe -> recipe.result().typeHolder().is(BountifulCooking.id(id))).toList();
		expect(test, found.size() == 1 && found.getFirst().ingredients().stream().anyMatch(ingredient -> ingredient.test(new ItemStack(substitute))) == expected,
			id + (expected ? "은(는) 대체 재료로 만들어야 한다" : "은(는) 원래 재료로 만들어야 한다"));
	}

	@GameTest
	public void vanillaFoodsNeedKitchenTools(final GameTestHelper test) {
		ItemStack none = ItemStack.EMPTY;
		ItemStack wheat = new ItemStack(Items.WHEAT);
		ItemStack milk = new ItemStack(Items.MILK_BUCKET);
		ItemStack sugar = new ItemStack(Items.SUGAR);
		ItemStack egg = new ItemStack(Items.EGG);
		ItemStack bowl = new ItemStack(Items.BOWL);
		ItemStack beetroot = new ItemStack(Items.BEETROOT);
		ItemStack brown = new ItemStack(Items.BROWN_MUSHROOM);
		ItemStack red = new ItemStack(Items.RED_MUSHROOM);
		cannotCraft(test, 3, wheat, wheat, wheat);
		cannotCraft(test, 3, wheat, new ItemStack(Items.COCOA_BEANS), wheat);
		cannotCraft(test, 3, milk, milk, milk, sugar, egg, sugar, wheat, wheat, wheat);
		cannotCraft(test, 3, new ItemStack(Items.PUMPKIN), sugar, egg);
		cannotCraft(test, 3, brown, red, bowl);
		cannotCraft(test, 3, beetroot, beetroot, beetroot, beetroot, beetroot, beetroot, none, bowl, none);
		for (Item mushroom : List.of(Items.BROWN_MUSHROOM, Items.RED_MUSHROOM, Items.SHELF_MUSHROOM)) {
			cannotCraft(test, 3, new ItemStack(Items.BAKED_POTATO), new ItemStack(Items.COOKED_RABBIT), bowl, new ItemStack(Items.CARROT), new ItemStack(mushroom), none);
			expect(test, makes(test, Tool.COOKING_POT, mushroom, Items.BOWL) == Items.MUSHROOM_STEW, mushroom + "로 버섯 스튜를 끓일 수 있어야 한다");
			expect(test, makes(test, Tool.COOKING_POT, Items.RABBIT, Items.POTATO, Items.CARROT, mushroom, Items.BOWL) == Items.RABBIT_STEW, mushroom + "로 토끼 스튜를 끓일 수 있어야 한다");
		}
		// 꽃마다 효과가 다른 수상한 스튜는 그대로 조합한다
		crafts(test, Items.SUSPICIOUS_STEW, 2, brown, red, bowl, new ItemStack(Items.POPPY));

		expect(test, makes(test, Tool.MORTAR, Items.WHEAT) == material("wheat_flour"), "밀은 밀가루가 되어야 한다");
		expect(test, makes(test, Tool.CUTTING_BOARD, material("wheat_flour")) == material("dough"), "밀가루는 반죽이 되어야 한다");
		expect(test, makes(test, Tool.OVEN, material("dough")) == Items.BREAD, "반죽은 빵이 되어야 한다");
		expect(test, makes(test, Tool.OVEN, material("wheat_flour"), Items.COCOA_BEANS) == Items.COOKIE, "쿠키를 구울 수 있어야 한다");
		expect(test, makes(test, Tool.OVEN, material("wheat_flour"), Items.EGG, Items.MILK_BUCKET, Items.SUGAR) == Items.CAKE, "케이크를 구울 수 있어야 한다");
		expect(test, makes(test, Tool.OVEN, material("dough"), Items.PUMPKIN, Items.SUGAR, Items.EGG) == Items.PUMPKIN_PIE, "호박 파이를 구울 수 있어야 한다");
		expect(test, makes(test, Tool.COOKING_POT, Items.BEETROOT, Items.BOWL) == Items.BEETROOT_SOUP, "비트 수프를 끓일 수 있어야 한다");
		SingleRecipeInput dough = new SingleRecipeInput(new ItemStack(material("dough")));
		for (RecipeType<? extends AbstractCookingRecipe> furnace : List.of(RecipeType.SMELTING, RecipeType.SMOKING)) {
			expect(test, test.getLevel().recipeAccess().getRecipeFor(furnace, dough, test.getLevel()).filter(recipe -> recipe.value().assemble(dough).is(Items.BREAD)).isPresent(), furnace + "에서도 반죽이 빵이 되어야 한다");
		}
		test.succeed();
	}

	private static void cannotCraft(final GameTestHelper test, final int width, final ItemStack... grid) {
		expect(test, crafted(test, width, grid).isEmpty(), "조합대에서 만들 수 없어야 한다: " + crafted(test, width, grid));
	}

	@GameTest
	public void dishesKnowTheirCountry(final GameTestHelper test) {
		Map.of("kimchi_stew", "korean", "sushi", "japanese", "mapo_tofu", "chinese", "bubble_tea", "chinese", "bouillabaisse", "french", "paella", "spanish", "hamburger", "american", "pad_thai", "thai").forEach((id, country) -> expect(
			test, BountifulCooking.FOODS.keySet().stream().anyMatch(food -> food.id().equals(id) && food.country().equals(java.util.Optional.of(country))), id + "의 나라는 " + country + "이어야 한다"
		));
		// 한국식 중식은 중화 요리가 아니라 그 밖에 둔다
		for (String id : List.of("jajangmyeon", "seafood_noodle_soup", "sweet_sour_pork", "black_bean_sauce")) {
			expect(test, BountifulCooking.FOODS.keySet().stream().anyMatch(food -> food.id().equals(id) && food.country().isEmpty()), id + "에는 나라를 적지 않아야 한다");
		}
		expect(test, Food.COUNTRIES.size() == 23, "나라 23곳이 있어야 한다: " + Food.COUNTRIES.size());
		for (String country : Food.COUNTRIES) {
			long dishes = BountifulCooking.FOODS.keySet().stream().filter(food -> food.isDish() && food.country().equals(java.util.Optional.of(country))).count();
			expect(test, dishes >= 15, country + "의 요리가 너무 적다: " + dishes);
		}
		expect(test, BountifulCooking.FOODS.keySet().stream().allMatch(food -> food.country().isEmpty() || Food.COUNTRIES.contains(food.country().get())), "목록에 없는 나라가 있다");
		test.succeed();
	}

	@GameTest
	public void tamarindSoursPadThaiAndJuice(final GameTestHelper test) {
		Item tamarind = item("orchardist:tamarind");
		expect(test, makes(test, Tool.DRINK_STATION, tamarind, Items.SUGAR) == material("tamarind_juice"), "타마린드와 설탕은 타마린드 주스가 되어야 한다");
		expect(test, makes(test, Tool.FRYING_PAN, material("noodles"), item("gain_grains:peanut"), item("garden_patch:garlic_chives"), tamarind, material("fish_sauce")) == material("pad_thai"), "팟타이는 타마린드로 만들어야 한다");
		test.succeed();
	}

	@GameTest
	public void anyFishMakesFishSauce(final GameTestHelper test) {
		// 낚시 모드가 있으면 그 물고기도 바닐라 생선처럼 쓰고, 독이 있는 복어는 받지 않는다
		Stream.concat(Stream.of("minecraft:cod", "minecraft:salmon"), FabricLoader.getInstance().isModLoaded("bountiful_seas") ? Stream.of("bountiful_seas:mackerel", "bountiful_seas:olm") : Stream.empty())
			.forEach(fish -> expect(test, makes(test, Tool.FERMENTER, item(fish), material("salt")) == material("fish_sauce"), fish + "로 액젓을 만들 수 있어야 한다"));
		expect(test, makes(test, Tool.FERMENTER, Items.PUFFERFISH, material("salt")) == Items.AIR, "복어로는 액젓을 만들 수 없어야 한다");
		if (FabricLoader.getInstance().isModLoaded("bountiful_seas")) {
			expect(test, makes(test, Tool.FERMENTER, item("bountiful_seas:freshwater_prawn"), material("salt")) == material("salted_shrimp"), "징거미새우로도 새우젓을 만들 수 있어야 한다");
			// 게는 네 가지 모두, 해산물은 나중에 더한 것까지 받는다
			for (String crab : List.of("crab", "swimming_crab", "snow_crab", "mitten_crab")) {
				expect(test, new ItemStack(item("bountiful_seas:" + crab)).is(TagKey.create(Registries.ITEM, BountifulCooking.id("crabs"))), crab + "는 게 묶음에 있어야 한다");
			}
			for (String seafood : List.of("oyster", "squid", "sea_urchin", "pond_snail")) {
				expect(test, new ItemStack(item("bountiful_seas:" + seafood)).is(TagKey.create(Registries.ITEM, BountifulCooking.id("seafood"))), seafood + "는 해산물 묶음에 있어야 한다");
			}
			// 그물로 잡는 것과 말린 것
			for (String shoal : List.of("anchovy", "sardine", "sand_lance", "gizzard_shad", "saury", "sardinella")) {
				expect(test, makes(test, Tool.FERMENTER, item("bountiful_seas:" + shoal), material("salt")) == material("fish_sauce"), shoal + "로 액젓을 만들 수 있어야 한다");
			}
			expect(test, makes(test, Tool.FERMENTER, item("bountiful_seas:anchovy"), material("salt"), material("olive_oil")) == material("anchovy_fillets"), "멸치에 올리브유를 더하면 앤초비가 되어야 한다");
			expect(test, makes(test, Tool.FERMENTER, item("bountiful_seas:paste_shrimp"), material("salt")) == material("salted_shrimp"), "젓새우로 새우젓을 만들 수 있어야 한다");
			for (String dried : List.of("dried_anchovy", "dried_sand_lance", "dried_sardinella")) {
				expect(test, makes(test, Tool.COOKING_POT, item("bountiful_seas:" + dried), Items.DRIED_KELP) == material("anchovy_broth"), dried + "로 멸치 육수를 낼 수 있어야 한다");
			}
			for (String dried : List.of("dried_krill", "dried_paste_shrimp")) {
				expect(test, makes(test, Tool.FERMENTER, item("bountiful_seas:" + dried), material("salt")) == material("shrimp_paste"), dried + "로 새우 페이스트를 만들 수 있어야 한다");
			}
			expect(test, makes(test, Tool.CUTTING_BOARD, material("cooked_rice"), item("bountiful_seas:flying_fish_roe"), material("vinegar"), Items.DRIED_KELP) == material("flying_fish_roe_gunkan"), "날치알로 군함말이를 만들 수 있어야 한다");
		}
		test.succeed();
	}

	private static Item makes(final GameTestHelper test, final Tool tool, final Item... ingredients) {
		List<ItemStack> stacks = Stream.of(ingredients).map(ItemStack::new).toList();
		return CookingRecipe.find(test.getLevel(), CookingRecipe.Input.of(tool, stacks)).map(recipe -> recipe.value().result().typeHolder().value()).orElse(Items.AIR);
	}

	@GameTest
	public void toolsCanBeCrafted(final GameTestHelper test) {
		ItemStack none = ItemStack.EMPTY;
		ItemStack iron = new ItemStack(Items.IRON_INGOT);
		ItemStack stick = new ItemStack(Items.STICK);
		ItemStack plank = new ItemStack(Items.OAK_PLANKS);
		ItemStack stone = new ItemStack(Items.COBBLESTONE);
		ItemStack copper = new ItemStack(Items.COPPER_INGOT);
		ItemStack bamboo = new ItemStack(Items.BAMBOO);
		ItemStack brick = new ItemStack(Items.BRICK);
		ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
		crafts(test, BountifulCooking.KITCHEN_KNIFE, 2, none, iron, stick, none);
		crafts(test, BountifulCooking.BUTCHER_KNIFE, 3, none, iron, iron, none, iron, iron, none, stick, none);
		crafts(test, tool("oil_press"), 3, plank, iron, plank, plank, copper, plank, stone, stone, stone);
		ItemStack bars = new ItemStack(Items.IRON_BARS);
		crafts(test, tool("fryer"), 3, iron, bars, iron, iron, iron, iron);
		ItemStack salt = new ItemStack(material("salt"));
		crafts(test, tool("salt_block"), 3, salt, salt, salt, salt, salt, salt, salt, salt, salt);
		crafts(test, material("salt"), 1, new ItemStack(BountifulCooking.SALT_BLOCK));
		ItemStack clay = new ItemStack(Items.CLAY);
		crafts(test, tool("salt_pan"), 3, plank, none, plank, clay, clay, clay);
		crafts(test, tool("cutting_board"), 3, plank, plank, plank, stick, stick, stick);
		crafts(test, tool("frying_pan"), 3, iron, iron, none, iron, iron, none, none, none, stick);
		crafts(test, tool("mortar"), 3, none, stick, none, stone, none, stone, stone, stone, stone);
		crafts(test, tool("cooking_pot"), 3, copper, none, copper, copper, copper, copper);
		crafts(test, tool("steamer"), 3, bamboo, bamboo, bamboo, bamboo, plank, bamboo, bamboo, bamboo, bamboo);
		crafts(test, tool("oven"), 3, brick, brick, brick, brick, new ItemStack(Items.FURNACE), brick, brick, iron, brick);
		crafts(test, tool("drink_station"), 3, bottle, copper, bottle, plank, plank, plank);
		crafts(test, tool("fermenter"), 3, brick, brick, brick, brick, new ItemStack(Items.BARREL), brick, brick, brick, brick);
		test.succeed();
	}

	private static void crafts(final GameTestHelper test, final Item expected, final int width, final ItemStack... grid) {
		List<Item> made = crafted(test, width, grid);
		expect(test, made.equals(List.of(expected)), expected + "의 조합법에서 나온 것: " + made);
	}

	private static List<Item> crafted(final GameTestHelper test, final int width, final ItemStack... grid) {
		CraftingInput input = CraftingInput.of(width, grid.length / width, List.of(grid));
		return test.getLevel().recipeAccess().getRecipes().stream()
			.filter(holder -> holder.value().getType() == RecipeType.CRAFTING)
			.map(holder -> (CraftingRecipe)holder.value())
			.filter(recipe -> recipe.matches(input, test.getLevel()))
			.map(recipe -> recipe.assemble(input).getItem()).toList();
	}

	// ---- 재료를 얻는 방법 ----

	@GameTest
	public void butcherKnifeAddsCutsAtTheirOwnChances(final GameTestHelper test) {
		int tries = 200;
		Map<Item, Integer> cuts = butcher(test, EntityTypes.COW, BountifulCooking.BUTCHER_KNIFE, tries);
		Map.of("beef_sirloin", 0.8, "beef_ribs", 0.45, "beef_brisket", 0.45, "beef_bones", 0.45, "tripe", 0.15, "oxtail", 0.15, "blood", 0.15).forEach((name, chance) -> {
			double spread = 5 * Math.sqrt(tries * chance * (1 - chance));
			expect(test, Math.abs(cuts.getOrDefault(material(name), 0) - tries * chance) < spread, name + "이 나온 횟수가 확률과 다르다: " + cuts.get(material(name)));
		});
		expect(test, cuts.get(Items.BEEF) == tries, "도축칼로 잡아도 바닐라 고기가 나와야 한다: " + cuts.get(Items.BEEF));
		for (var animal : Map.of(EntityTypes.PIG, "pork_belly", EntityTypes.CHICKEN, "chicken_leg", EntityTypes.SHEEP, "lamb_ribs", EntityTypes.MOOSHROOM, "beef_sirloin").entrySet()) {
			expect(test, butcher(test, animal.getKey(), BountifulCooking.BUTCHER_KNIFE, 20).containsKey(material(animal.getValue())), animal.getValue() + "이 나와야 한다");
		}
		Map<Item, Integer> usual = butcher(test, EntityTypes.COW, Items.IRON_SWORD, 20);
		expect(test, usual.keySet().equals(java.util.Set.of(Items.BEEF, Items.LEATHER)), "다른 무기로는 바닐라 것만 나와야 한다: " + usual.keySet());
		test.succeed();
	}

	/** 동물을 잡아서, 아이템마다 몇 마리에서 나왔는지 센다. */
	private static Map<Item, Integer> butcher(final GameTestHelper test, final EntityType<? extends Mob> animal, final Item weapon, final int count) {
		Player player = test.makeMockServerPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(weapon));
		Map<Item, Integer> found = new HashMap<>();
		for (int i = 0; i < count; i++) {
			Mob victim = test.spawnWithNoFreeWill(animal, TOOL);
			victim.setBaby(false);
			test.hurt(victim, test.getLevel().damageSources().playerAttack(player), 1000.0F);
			victim.discard();
			List<ItemEntity> drops = test.getEntities(EntityTypes.ITEM, TOOL, 4.0);
			drops.stream().map(drop -> drop.getItem().getItem()).distinct().forEach(item -> found.merge(item, 1, Integer::sum));
			drops.forEach(ItemEntity::discard);
		}
		return found;
	}

	// 시험 서버는 쉬지 않고 돌아 300틱도 0.2초가 안 된다. 빛은 다른 스레드가 계산하므로 넉넉히 기다린다
	@GameTest(skyAccess = true, maxTicks = 20000)
	public void saltPanDriesSeawaterInBrightLight(final GameTestHelper test) {
		Block pan = BountifulCooking.SALT_PAN;
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		biome(test, Biomes.PLAINS);
		test.setBlock(TOOL, pan);
		use(test, player, new ItemStack(Items.WATER_BUCKET));
		expect(test, salt(test) == 0 && player.getMainHandItem().is(Items.WATER_BUCKET), "민물로는 염전을 채울 수 없어야 한다");
		biome(test, Biomes.BEACH);
		use(test, player, new ItemStack(Items.WATER_BUCKET));
		expect(test, salt(test) == 1 && player.getMainHandItem().is(Items.BUCKET), "해변에서는 물 양동이로 채울 수 있어야 한다");
		// 위에서 바꾼 해변은 동쪽으로 8칸까지다. 바이옴의 경계는 몇 칸 어긋날 수 있다
		BlockPos edge = test.absolutePos(TOOL).east(8);
		expect(test, SaltPanBlock.isNearSea(test.getLevel(), edge.east(SaltPanBlock.SEA_DISTANCE - 6)), "해변에서 가까운 곳도 바다 근처여야 한다");
		expect(test, !SaltPanBlock.isNearSea(test.getLevel(), edge.east(SaltPanBlock.SEA_DISTANCE + 8)), "해변에서 먼 곳은 바다 근처가 아니어야 한다");
		// 시험 월드가 밤일 수 있으므로 낮으로 바꾼다. 밝기는 다음 틱에 계산된다
		test.setTime(6000);
		test.runAfterDelay(5, () -> this.saltDries(test, player));
	}

	private void saltDries(final GameTestHelper test, final Player player) {
		ServerLevel level = test.getLevel();
		float rain = level.getRainLevel(1.0F);
		level.setRainLevel(0.0F);
		test.setBlock(TOOL, BountifulCooking.SALT_PAN.defaultBlockState().setValue(SaltPanBlock.STAGE, SaltPanBlock.FILLED));
		tick(test, 200);
		expect(test, salt(test) == SaltPanBlock.SALT, "낮에 마르면 소금이 되어야 한다: " + salt(test));
		use(test, player, ItemStack.EMPTY);
		int salt = dropped(test, material("salt"));
		expect(test, salt >= 1 && salt <= 3 && salt(test) == 0, "소금 1~3개가 나오고 비어야 한다: " + salt);
		tick(test, 200);
		expect(test, salt(test) == 0, "옆에 물이 없으면 저절로 차지 않아야 한다");
		test.setBlock(TOOL.east(), Blocks.WATER);
		tick(test, 1);
		expect(test, salt(test) == 1, "옆에 물이 있으면 저절로 차야 한다");
		// 비를 맞으면 묽어지고, 어두우면 마르지 않으며, 횃불 빛으로도 마른다
		test.setBlock(TOOL, BountifulCooking.SALT_PAN.defaultBlockState().setValue(SaltPanBlock.STAGE, 3));
		level.setRainLevel(1.0F);
		tick(test, 1);
		level.setRainLevel(rain);
		expect(test, salt(test) == 1, "비를 맞으면 다시 묽어져야 한다: " + salt(test));
		for (Direction side : Direction.values()) {
			if (side != Direction.DOWN) {
				test.setBlock(TOOL.above().relative(side), Blocks.STONE);
			}
		}
		for (Direction side : Direction.Plane.HORIZONTAL) {
			test.setBlock(TOOL.relative(side), Blocks.STONE);
		}
		test.setBlock(TOOL.below(), Blocks.STONE);
		// 빛은 다른 스레드가 계산하므로 바뀔 때까지 기다린다
		test.startSequence()
			.thenWaitUntil(() -> expect(test, light(test) == 0, "어두워져야 한다"))
			.thenExecute(() -> {
				tick(test, 200);
				expect(test, salt(test) == 1, "어두운 곳에서는 마르지 않아야 한다: " + salt(test));
				test.setBlock(TOOL.above(), Blocks.TORCH);
			})
			.thenWaitUntil(() -> expect(test, light(test) > 9, "횃불을 놓으면 밝아져야 한다"))
			.thenExecute(() -> {
				tick(test, 200);
				expect(test, salt(test) == SaltPanBlock.SALT, "횃불 빛으로도 말라야 한다: " + salt(test));
			})
			.thenSucceed();
	}

	private static int light(final GameTestHelper test) {
		return test.getLevel().getMaxLocalRawBrightness(test.absolutePos(TOOL.above()));
	}

	private static int salt(final GameTestHelper test) {
		return test.getBlockState(TOOL).getValue(SaltPanBlock.STAGE);
	}

	private static void tick(final GameTestHelper test, final int times) {
		BlockPos pos = test.absolutePos(TOOL);
		for (int i = 0; i < times; i++) {
			test.getLevel().getBlockState(pos).randomTick(test.getLevel(), pos, test.getLevel().getRandom());
		}
	}

	private static void biome(final GameTestHelper test, final ResourceKey<Biome> biome) {
		BlockPos center = test.absolutePos(TOOL);
		FillBiomeCommand.fill(test.getLevel(), center.offset(-8, -8, -8), center.offset(8, 8, 8), test.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome));
		expect(test, test.getLevel().getBiome(center).is(biome), "시험할 바이옴으로 바뀌지 않았다");
	}

	@GameTest
	public void bambooShootsRiseBesideFullGrownBamboo(final GameTestHelper test) {
		BlockPos.betweenClosed(TOOL.offset(-2, -1, -2), TOOL.offset(2, -1, 2)).forEach(pos -> test.setBlock(pos, Blocks.GRASS_BLOCK));
		BlockState stalk = Blocks.BAMBOO.defaultBlockState();
		for (int y = 0; y < 3; y++) {
			test.setBlock(TOOL.above(y), stalk);
		}
		tick(test, 2000);
		expect(test, shoots(test).isEmpty(), "덜 자란 대나무 곁에는 죽순이 나지 않아야 한다");
		// 덜 자란 대나무는 시험 중에 더 자랐으므로 맨 위를 찾아 다 자란 것으로 바꾼다
		int top = 0;
		while (test.getBlockState(TOOL.above(top + 1)).is(Blocks.BAMBOO)) {
			top++;
		}
		test.setBlock(TOOL.above(top), test.getBlockState(TOOL.above(top)).setValue(BambooStalkBlock.STAGE, BambooStalkBlock.STAGE_DONE_GROWING));
		tick(test, 3000);
		List<BlockPos> shoots = shoots(test);
		expect(test, shoots.size() == BambooShootBlock.MOST_SHOOTS, "다 자란 대나무 곁에 죽순이 두 개까지만 나야 한다: " + shoots.size());
		test.getLevel().destroyBlock(test.absolutePos(shoots.getFirst()), true);
		expect(test, dropped(test, material("bamboo_shoot")) == 1 && dropped(test, Items.BAMBOO) == 0, "죽순을 캐면 죽순이 나와야 한다");
		BlockPos pos = test.absolutePos(shoots.getLast());
		for (int i = 0; i < 500 && test.getLevel().getBlockState(pos).is(BountifulCooking.BAMBOO_SHOOT); i++) {
			test.getLevel().getBlockState(pos).randomTick(test.getLevel(), pos, test.getLevel().getRandom());
		}
		expect(test, test.getLevel().getBlockState(pos).is(Blocks.BAMBOO_SAPLING), "캐지 않은 죽순은 대나무로 자라야 한다");
		test.succeed();
	}

	private static List<BlockPos> shoots(final GameTestHelper test) {
		return BlockPos.betweenClosedStream(TOOL.offset(-2, 0, -2), TOOL.offset(2, 0, 2)).map(BlockPos::immutable).filter(pos -> test.getBlockState(pos).is(BountifulCooking.BAMBOO_SHOOT)).toList();
	}

	@GameTest
	public void rockSaltLiesUnderTheSea(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		var key = ResourceKey.create(Registries.PLACED_FEATURE, BountifulCooking.id("rock_salt"));
		level.registryAccess().lookupOrThrow(Registries.BIOME).listElements().forEach(biome -> expect(
			test, biome.is(BiomeTags.IS_OCEAN) == biome.value().getGenerationSettings().features().stream().anyMatch(step -> step.stream().anyMatch(vein -> vein.is(key))),
			biome.key().identifier() + "의 암염이 규칙과 다르다"
		));
		BlockPos.betweenClosed(TOOL.offset(-2, -1, -2), TOOL.offset(2, 3, 2)).forEach(pos -> test.setBlock(pos, Blocks.STONE));
		// 차례 기능을 그대로 쓰면 옆의 시험까지 닿으므로, 바깥쪽 암염과 가운데의 소금 블록을 따로 놓아 본다
		var vein = level.registryAccess().lookupOrThrow(Registries.FEATURE).getOrThrow(ResourceKey.create(Registries.FEATURE, BountifulCooking.id("rock_salt"))).value().getSubFeatures().toList();
		expect(test, vein.size() == 2, "광맥은 암염과 소금 블록으로 이루어져야 한다: " + vein.size());
		for (int i = 0; i < 20; i++) {
			vein.getFirst().value().place(level, level.getChunkSource().getGenerator(), level.getRandom(), test.absolutePos(TOOL.above()));
		}
		BlockPos salt = BlockPos.betweenClosedStream(TOOL.offset(-2, -1, -2), TOOL.offset(2, 3, 2)).filter(pos -> test.getBlockState(pos).is(BountifulCooking.ROCK_SALT)).findFirst().map(BlockPos::immutable).orElse(null);
		expect(test, salt != null, "돌 속에 암염이 생겨야 한다");
		List<ItemStack> drops = Block.getDrops(BountifulCooking.ROCK_SALT.defaultBlockState(), level, test.absolutePos(salt), null, null, new ItemStack(Items.IRON_PICKAXE));
		expect(test, drops.size() == 1 && drops.getFirst().is(material("rock_salt_chunk")) && drops.getFirst().getCount() <= 3, "암염을 캐면 암염 조각이 나와야 한다: " + drops);
		expect(test, makes(test, Tool.MORTAR, material("rock_salt_chunk")) == material("salt"), "암염 조각은 절구에서 소금이 되어야 한다");
		for (int i = 0; i < 5; i++) {
			vein.getLast().value().place(level, level.getChunkSource().getGenerator(), level.getRandom(), test.absolutePos(TOOL.above()));
		}
		expect(test, BlockPos.betweenClosedStream(TOOL.offset(-2, -1, -2), TOOL.offset(2, 3, 2)).anyMatch(pos -> test.getBlockState(pos).is(BountifulCooking.SALT_BLOCK)), "광맥 가운데의 암염은 소금 블록이 되어야 한다");
		test.succeed();
	}

	@GameTest
	public void glassNoodlesAndOysterSauceAreCooked(final GameTestHelper test) {
		Item glassNoodles = material("glass_noodles"), oysterSauce = material("oyster_sauce"), soySauce = material("soy_sauce");
		expect(test, makes(test, Tool.COOKING_POT, material("starch")) == glassNoodles, "전분을 삶으면 당면이 되어야 한다");
		expect(test, makes(test, Tool.FRYING_PAN, glassNoodles, item("garden_patch:spinach"), item("fungi_folk:wood_ear"), Items.CARROT, soySauce) == material("japchae"), "당면으로 잡채를 만들 수 있어야 한다");
		expect(test, makes(test, Tool.FRYING_PAN, material("noodles"), item("garden_patch:spinach"), item("fungi_folk:wood_ear"), Items.CARROT, soySauce) == Items.AIR, "면으로는 잡채를 만들 수 없어야 한다");
		if (FabricLoader.getInstance().isModLoaded("bountiful_seas")) {
			expect(test, makes(test, Tool.COOKING_POT, item("bountiful_seas:oyster"), soySauce, Items.SUGAR, material("salt"), material("starch")) == oysterSauce, "굴로 굴소스를 만들 수 있어야 한다");
		}
		for (Item sauce : List.of(oysterSauce, soySauce)) {
			expect(test, makes(test, Tool.FRYING_PAN, item("garden_patch:bok_choy"), item("garden_patch:garlic"), sauce) == material("bok_choy_stir_fry"), sauce + "로 청경채볶음을 만들 수 있어야 한다");
		}
		test.succeed();
	}

	@GameTest
	public void sproutsBecomeDishes(final GameTestHelper test) {
		Item salt = material("salt"), sesameOil = material("sesame_oil");
		expect(test, makes(test, Tool.CUTTING_BOARD, material("soybean_sprouts"), sesameOil, salt) == material("soybean_sprout_salad"), "콩나물로 콩나물무침을 만들 수 있어야 한다");
		expect(test, makes(test, Tool.CUTTING_BOARD, material("mung_bean_sprouts"), sesameOil, salt) == material("mung_sprout_salad"), "숙주로 숙주나물을 만들 수 있어야 한다");
		expect(test, makes(test, Tool.CUTTING_BOARD, material("tofu"), material("daikon_sprouts"), material("soy_sauce")) == material("chilled_tofu"), "무순으로 냉두부를 만들 수 있어야 한다");
		expect(test, makes(test, Tool.DRINK_STATION, material("buckwheat_sprouts"), Items.APPLE, item("orchardist:lemon")) == material("sprout_juice"), "메밀싹으로 새싹주스를 만들 수 있어야 한다");
		test.succeed();
	}

	@GameTest
	public void maltAndBarleyBrewTheSame(final GameTestHelper test) {
		for (Item malt : List.of(material("barley_malt"), item("gain_grains:barley"))) {
			expect(test, makes(test, Tool.FERMENTER, malt, item("spice_route:hop")) == material("beer"), malt + "로 맥주를 만들 수 있어야 한다");
			expect(test, makes(test, Tool.FERMENTER, malt, material("cooked_rice"), Items.SUGAR) == material("sikhye"), malt + "로 식혜를 만들 수 있어야 한다");
		}
		test.succeed();
	}

	@GameTest(maxTicks = 220)
	public void oilComesFromThePress(final GameTestHelper test) {
		expect(test, makes(test, Tool.OIL_PRESS, Items.PUMPKIN_SEEDS) == material("cooking_oil") && makes(test, Tool.MORTAR, Items.PUMPKIN_SEEDS) == Items.AIR, "식용유는 기름틀에서만 짜야 한다");
		expect(test, makes(test, Tool.OIL_PRESS, item("gain_grains:sesame")) == material("sesame_oil"), "깨는 참기름이 되어야 한다");
		expect(test, makes(test, Tool.OIL_PRESS, item("orchardist:olive")) == material("olive_oil"), "올리브는 올리브유가 되어야 한다");
		expect(test, makes(test, Tool.OIL_PRESS, item("cash_crops:rapeseed")) == material("canola_oil"), "유채는 카놀라유가 되어야 한다");
		for (Item oil : List.of(material("cooking_oil"), material("canola_oil"))) {
			expect(test, makes(test, Tool.FRYING_PAN, Items.BROWN_MUSHROOM, oil) == material("stir_fried_mushrooms"), oil + "로 버섯을 볶을 수 있어야 한다");
		}
		MachineBlockEntity press = machine(test, Tool.OIL_PRESS);
		press.setItem(0, new ItemStack(Items.PUMPKIN_SEEDS));
		press(test, press, MachineMenu.START);
		test.succeedWhen(() -> expectResult(test, press, material("cooking_oil"), 2));
	}

	@GameTest
	public void cutsReplaceVanillaMeat(final GameTestHelper test) {
		// 부위는 바닐라 고기를 쓰던 요리에도 들어가고, 바닐라 고기로 만들던 요리는 그대로 만들어진다
		for (Item pork : List.of(Items.PORKCHOP, material("pork_belly"), material("pork_neck"))) {
			expect(test, makes(test, Tool.STEAMER, material("dough"), pork, item("garden_patch:garlic_chives"), material("tofu")) == material("dumplings"), pork + "로 만두를 빚을 수 있어야 한다");
		}
		for (Item bacon : List.of(Items.PORKCHOP, material("bacon"))) {
			expect(test, makes(test, Tool.COOKING_POT, material("noodles"), Items.EGG, material("cheese"), bacon) == material("carbonara"), bacon + "로 카르보나라를 만들 수 있어야 한다");
		}
		expect(test, makes(test, Tool.COOKING_POT, material("gelatin"), Items.SWEET_BERRIES, Items.SUGAR) == material("berry_jelly"), "젤라틴으로 젤리를 굳힐 수 있어야 한다");
		test.succeed();
	}

	// ---- 도마 ----

	@GameTest
	public void cuttingBoardNeedsThreeCuts(final GameTestHelper test) {
		place(test, Tool.CUTTING_BOARD);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		ItemStack dough = new ItemStack(material("dough"), 2);
		use(test, player, dough);
		expect(test, dough.getCount() == 1, "반죽이 1개 올라가야 한다");
		use(test, player, dough);
		expect(test, dough.getCount() == 1, "같은 재료는 두 번 올라가지 않아야 한다");
		ItemStack knife = new ItemStack(BountifulCooking.KITCHEN_KNIFE);
		use(test, player, knife);
		use(test, player, knife);
		expect(test, dropped(test, material("noodles")) == 0 && knife.getDamageValue() == 0, "두 번 칼질로는 끝나지 않아야 한다");
		use(test, player, knife);
		expect(test, dropped(test, material("noodles")) == 1, "세 번 칼질하면 면이 나와야 한다");
		expect(test, knife.getDamageValue() == 1, "요리 하나에 칼 내구도가 1 닳아야 한다");
		expect(test, hand(test).isEmpty(), "재료를 다 써야 한다");
		test.succeed();
	}

	@GameTest
	public void doughIsKneadedByHand(final GameTestHelper test) {
		place(test, Tool.CUTTING_BOARD);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		use(test, player, new ItemStack(material("wheat_flour")));
		use(test, player, ItemStack.EMPTY);
		use(test, player, ItemStack.EMPTY);
		expect(test, dropped(test, material("dough")) == 0 && !hand(test).isEmpty(), "두 번으로는 끝나지 않아야 한다");
		use(test, player, ItemStack.EMPTY);
		expect(test, dropped(test, material("dough")) == 1 && hand(test).isEmpty(), "빈손으로 세 번 누르면 반죽이 나와야 한다");
		// 웅크리면 반죽하지 않고 돌려받는다
		use(test, player, new ItemStack(material("wheat_flour")));
		player.setShiftKeyDown(true);
		use(test, player, ItemStack.EMPTY);
		expect(test, hand(test).isEmpty() && player.getInventory().countItem(material("wheat_flour")) == 1, "웅크린 빈손으로는 밀가루를 돌려받아야 한다");
		player.setShiftKeyDown(false);
		// 칼질해야 하는 것은 빈손으로 만들 수 없다
		use(test, player, new ItemStack(material("dough")));
		use(test, player, ItemStack.EMPTY);
		expect(test, hand(test).isEmpty() && player.getInventory().countItem(material("dough")) == 1, "면은 빈손으로 만들 수 없어야 한다");
		test.succeed();
	}

	@GameTest
	public void cuttingBoardGivesBackAndRejects(final GameTestHelper test) {
		place(test, Tool.CUTTING_BOARD);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		use(test, player, new ItemStack(Items.DIRT));
		expect(test, hand(test).isEmpty(), "재료가 아닌 것은 올라가지 않아야 한다");
		use(test, player, new ItemStack(Items.WHEAT));
		use(test, player, ItemStack.EMPTY);
		expect(test, hand(test).isEmpty() && player.getInventory().hasAnyMatching(stack -> stack.is(Items.WHEAT)), "빈손으로 재료를 돌려받아야 한다");
		// 요리법에 없는 재료는 이상한 음식이 된다
		use(test, player, new ItemStack(Items.WHEAT));
		for (int i = 0; i < HandToolBlockEntity.CUTS; i++) {
			use(test, player, new ItemStack(BountifulCooking.KITCHEN_KNIFE));
		}
		expect(test, dropped(test, BountifulCooking.STRANGE_FOOD) == 1, "이상한 음식이 나와야 한다");
		test.succeed();
	}

	// ---- 프라이팬 ----

	@GameTest(maxTicks = 500)
	public void fryingPanCooksThenBurns(final GameTestHelper test) {
		place(test, Tool.FRYING_PAN);
		test.setBlock(TOOL.below(), Blocks.MAGMA_BLOCK);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		use(test, player, new ItemStack(Items.EGG));
		test.runAfterDelay(50, () -> {
			expect(test, onPan(test).is(Items.EGG), "시작하기 전에는 익지 않아야 한다");
			use(test, player, ItemStack.EMPTY);
		});
		test.runAfterDelay(200, () -> expect(test, onPan(test).is(Items.EGG), "8초가 걸려야 한다"));
		test.runAfterDelay(220, () -> expect(test, onPan(test).is(material("fried_egg")), "다 익어야 한다"));
		test.runAfterDelay(200 + HandToolBlockEntity.BURNS_AFTER, () -> expect(test, onPan(test).is(material("fried_egg")), "10초가 되기 전에는 타지 않아야 한다"));
		test.runAfterDelay(220 + HandToolBlockEntity.BURNS_AFTER, () -> {
			expect(test, onPan(test).is(BountifulCooking.BURNT_FOOD), "10초 넘게 두면 타야 한다");
			use(test, player, ItemStack.EMPTY);
			expect(test, hand(test).isEmpty() && player.getInventory().hasAnyMatching(stack -> stack.is(BountifulCooking.BURNT_FOOD)), "빈손으로 꺼내야 한다");
			test.succeed();
		});
	}

	@GameTest(maxTicks = 300)
	public void fryingPanStopsWhenIngredientIsTaken(final GameTestHelper test) {
		place(test, Tool.FRYING_PAN);
		test.setBlock(TOOL.below(), Blocks.MAGMA_BLOCK);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		use(test, player, new ItemStack(Items.EGG));
		use(test, player, ItemStack.EMPTY);
		test.runAfterDelay(20, () -> {
			player.setShiftKeyDown(true);
			use(test, player, ItemStack.EMPTY);
			expect(test, hand(test).isEmpty() && player.getInventory().hasAnyMatching(stack -> stack.is(Items.EGG)), "웅크리고 우클릭하면 볶던 재료를 돌려받아야 한다");
			player.setShiftKeyDown(false);
			use(test, player, new ItemStack(Items.EGG));
		});
		test.runAfterDelay(200, () -> {
			expect(test, onPan(test).is(Items.EGG), "멈춘 뒤에는 다시 시작해야 익는다");
			test.succeed();
		});
	}

	@GameTest(maxTicks = 400)
	public void fryingPanWaitsForFire(final GameTestHelper test) {
		place(test, Tool.FRYING_PAN);
		BlockState campfire = Blocks.CAMPFIRE.defaultBlockState();
		test.setBlock(TOOL.below(), campfire.setValue(BlockStateProperties.LIT, false));
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		use(test, player, new ItemStack(Items.EGG));
		use(test, player, ItemStack.EMPTY);
		test.runAfterDelay(100, () -> {
			expect(test, onPan(test).is(Items.EGG), "꺼진 모닥불로는 익지 않아야 한다");
			test.setBlock(TOOL.below(), campfire.setValue(BlockStateProperties.LIT, true));
		});
		test.runAfterDelay(280, () -> {
			expect(test, onPan(test).is(material("fried_egg")), "불을 켜면 익어야 한다");
			test.succeed();
		});
	}

	// ---- 화면이 있는 도구 ----

	@GameTest(maxTicks = 500)
	public void mortarKeepsGoingUntilIngredientsRunOut(final GameTestHelper test) {
		MachineBlockEntity mortar = machine(test, Tool.MORTAR);
		mortar.setItem(0, new ItemStack(Items.WHEAT, 2));
		mortar.setItem(3, new ItemStack(Items.WHEAT, 1));
		test.runAfterDelay(110, () -> {
			expect(test, mortar.getItem(RESULT).isEmpty(), "시작을 누르기 전에는 만들지 않아야 한다");
			press(test, mortar, MachineMenu.START);
		});
		test.runAfterDelay(110 + 105, () -> expectResult(test, mortar, material("wheat_flour"), 1));
		test.runAfterDelay(110 + 205, () -> expectResult(test, mortar, material("wheat_flour"), 2));
		test.succeedWhen(() -> {
			expectResult(test, mortar, material("wheat_flour"), 3);
			expect(test, mortar.getItem(0).isEmpty() && mortar.getItem(3).isEmpty(), "재료를 다 써야 한다");
		});
	}

	@GameTest(maxTicks = 300)
	public void wrongMixtureTurnsStrangeOnce(final GameTestHelper test) {
		MachineBlockEntity mortar = machine(test, Tool.MORTAR);
		mortar.setItem(0, new ItemStack(Items.WHEAT, 5));
		mortar.setItem(1, new ItemStack(Items.CARROT, 5));
		press(test, mortar, MachineMenu.START);
		test.runAfterDelay(250, () -> {
			expectResult(test, mortar, BountifulCooking.STRANGE_FOOD, 1);
			expect(test, mortar.getItem(0).getCount() == 4 && mortar.getItem(1).getCount() == 4, "재료는 한 번만 써야 한다");
			test.succeed();
		});
	}

	@GameTest(maxTicks = 600)
	public void potNeedsFireUnderneath(final GameTestHelper test) {
		MachineBlockEntity pot = machine(test, Tool.COOKING_POT);
		pot.setItem(0, new ItemStack(item("gain_grains:soybean")));
		press(test, pot, MachineMenu.START);
		test.runAfterDelay(220, () -> {
			expect(test, pot.getItem(RESULT).isEmpty(), "불이 없으면 끓지 않아야 한다");
			test.setBlock(TOOL.below(), Blocks.MAGMA_BLOCK);
		});
		test.runAfterDelay(220 + 190, () -> expect(test, pot.getItem(RESULT).isEmpty(), "10초가 걸려야 한다"));
		test.runAfterDelay(220 + 210, () -> {
			expectResult(test, pot, material("tofu"), 1);
			test.succeed();
		});
	}

	@GameTest
	public void fryerReusesItsOilAndLeavesUsedOil(final GameTestHelper test) {
		MachineBlockEntity fryer = machine(test, Tool.FRYER);
		test.setBlock(TOOL.below(), Blocks.MAGMA_BLOCK);
		for (String oil : List.of("cooking_oil", "canola_oil", "olive_oil", "lard")) {
			expect(test, fryer.canPlaceItem(FUEL, new ItemStack(material(oil))) && !fryer.canPlaceItem(0, new ItemStack(material(oil))), oil + "은 기름 칸에만 들어가야 한다");
		}
		expect(test, !fryer.canPlaceItem(FUEL, new ItemStack(material("sesame_oil"))) && !fryer.canPlaceItem(FUEL, new ItemStack(Items.COAL)), "참기름과 석탄은 기름 칸에 들어가지 않아야 한다");
		expect(test, makes(test, Tool.FRYING_PAN, Items.POTATO, material("cooking_oil")) == Items.AIR, "튀김은 프라이팬으로 만들 수 없어야 한다");
		fryer.setItem(0, new ItemStack(Items.POTATO, 10));
		press(test, fryer, MachineMenu.START);
		run(test, fryer, 200);
		expect(test, fryer.getItem(RESULT).isEmpty() && !fryer.wantsFire(), "기름이 없으면 튀기지도, 아래 오븐의 연료를 쓰지도 않아야 한다");
		fryer.setItem(FUEL, new ItemStack(material("cooking_oil"), 2));
		run(test, fryer, 160);
		expectResult(test, fryer, material("french_fries"), 1);
		expect(test, fryer.getItem(FUEL).getCount() == 1 && fryer.getItem(MachineBlockEntity.LEFTOVERS).isEmpty(), "기름은 처음에 1개만 부어야 한다");
		run(test, fryer, 160 * (MachineBlockEntity.FRIES - 1));
		expectResult(test, fryer, material("french_fries"), MachineBlockEntity.FRIES);
		ItemStack used = fryer.getItem(MachineBlockEntity.LEFTOVERS);
		expect(test, used.is(BountifulCooking.USED_OIL) && used.getCount() == 1 && used.has(DataComponents.COOKING_FUEL), "8번 튀기면 연료로 쓸 수 있는 폐식용유가 나와야 한다: " + used);
		run(test, fryer, 400);
		expectResult(test, fryer, material("french_fries"), MachineBlockEntity.FRIES);
		expect(test, fryer.getItem(FUEL).getCount() == 1, "폐식용유를 꺼내기 전에는 새 기름을 붓지 않아야 한다");
		fryer.setItem(MachineBlockEntity.LEFTOVERS, ItemStack.EMPTY);
		run(test, fryer, 320);
		expectResult(test, fryer, material("french_fries"), 10);
		expect(test, fryer.getItem(FUEL).isEmpty(), "폐식용유를 꺼내면 새 기름을 부어야 한다");
		test.succeed();
	}

	private static void run(final GameTestHelper test, final MachineBlockEntity machine, final int ticks) {
		for (int i = 0; i < ticks; i++) {
			machine.tick(test.getLevel());
		}
	}

	@GameTest(maxTicks = 400)
	public void ovenBurnsFuelAndHeatsToolAbove(final GameTestHelper test) {
		place(test, Tool.OVEN);
		test.setBlock(TOOL.above(), BountifulCooking.TOOLS.get(Tool.STEAMER));
		MachineBlockEntity oven = test.getBlockEntity(TOOL, MachineBlockEntity.class);
		MachineBlockEntity steamer = test.getBlockEntity(TOOL.above(), MachineBlockEntity.class);
		oven.setItem(FUEL, new ItemStack(Items.COAL, 2));
		steamer.setItem(0, new ItemStack(item("gain_grains:corn")));
		test.runAfterDelay(20, () -> {
			expect(test, oven.getItem(FUEL).getCount() == 2, "쓸 데가 없으면 연료를 태우지 않아야 한다");
			press(test, steamer, MachineMenu.START);
		});
		test.runAfterDelay(20 + 310, () -> {
			expectResult(test, steamer, material("steamed_corn"), 1);
			expect(test, oven.getItem(FUEL).getCount() == 1, "석탄을 1개 태워야 한다");
			expect(test, test.getBlockState(TOOL).getValue(KitchenBlock.LIT), "오븐이 켜져 있어야 한다");
			test.succeed();
		});
	}

	@GameTest(maxTicks = 1000)
	public void ovenFoodBurnsAfterThirtySeconds(final GameTestHelper test) {
		MachineBlockEntity oven = machine(test, Tool.OVEN);
		oven.setItem(0, new ItemStack(material("butter")));
		oven.setItem(1, new ItemStack(material("dough")));
		oven.setItem(FUEL, new ItemStack(Items.COAL));
		press(test, oven, MachineMenu.START);
		test.runAfterDelay(MachineBlockEntity.BURNS_AFTER + 180, () -> expectResult(test, oven, material("croissant"), 1));
		test.runAfterDelay(MachineBlockEntity.BURNS_AFTER + 220, () -> {
			expectResult(test, oven, BountifulCooking.BURNT_FOOD, 1);
			test.succeed();
		});
	}

	@GameTest
	public void fuelBucketDoesNotPushOutLeftovers(final GameTestHelper test) {
		MachineBlockEntity oven = machine(test, Tool.OVEN);
		oven.setItem(0, new ItemStack(Items.BEEF));
		oven.setItem(1, new ItemStack(Items.EGG));
		oven.setItem(2, new ItemStack(material("curry_powder")));
		oven.setItem(3, new ItemStack(Items.MILK_BUCKET));
		// 빈 양동이가 1개만 더 들어간다
		oven.setItem(MachineBlockEntity.LEFTOVERS, new ItemStack(Items.BUCKET, 16));
		oven.setItem(MachineBlockEntity.LEFTOVERS + 1, new ItemStack(Items.BUCKET, 15));
		oven.setItem(FUEL, new ItemStack(Items.STICK, 2));
		press(test, oven, MachineMenu.START);
		oven.tick(test.getLevel());
		// 다시 시작해서, 막대기 2개가 다 타는 틱에 요리가 끝나게 한다
		press(test, oven, MachineMenu.START);
		press(test, oven, MachineMenu.START);
		for (int i = 0; i < 199; i++) {
			oven.tick(test.getLevel());
		}
		expect(test, oven.getItem(RESULT).isEmpty() && oven.getItem(FUEL).isEmpty(), "연료를 다 쓰고 한 틱이 남아야 한다");
		oven.setItem(FUEL, new ItemStack(Items.LAVA_BUCKET));
		oven.tick(test.getLevel());
		expectResult(test, oven, material("bobotie"), 1);
		expect(test, oven.getItem(FUEL).isEmpty(), "같은 틱에 용암을 써야 한다");
		int inside = oven.getItem(MachineBlockEntity.LEFTOVERS).getCount() + oven.getItem(MachineBlockEntity.LEFTOVERS + 1).getCount();
		expect(test, inside == 32 && dropped(test, Items.BUCKET) == 1, "자리가 없는 양동이 1개는 떨어져야 한다: " + inside + ", " + dropped(test, Items.BUCKET));
		test.succeed();
	}

	@GameTest(maxTicks = 200)
	public void emptyBucketAndBottleComeBack(final GameTestHelper test) {
		MachineBlockEntity station = machine(test, Tool.DRINK_STATION);
		station.setItem(0, new ItemStack(Items.MILK_BUCKET));
		station.setItem(1, new ItemStack(Items.HONEY_BOTTLE));
		station.setItem(2, new ItemStack(item("spice_route:turmeric")));
		press(test, station, MachineMenu.START);
		test.runAfterDelay(110, () -> {
			expectResult(test, station, material("golden_milk"), 1);
			List<Item> left = List.of(station.getItem(MachineBlockEntity.LEFTOVERS).getItem(), station.getItem(MachineBlockEntity.LEFTOVERS + 1).getItem());
			expect(test, left.containsAll(List.of(Items.BUCKET, Items.GLASS_BOTTLE)), "빈 양동이와 빈 병이 남아야 한다: " + left);
			test.succeed();
		});
	}

	@GameTest
	public void fermentingTakesFiveMinutes(final GameTestHelper test) {
		MachineBlockEntity fermenter = machine(test, Tool.FERMENTER);
		fermenter.setItem(0, new ItemStack(Items.MILK_BUCKET));
		fermenter.setItem(1, new ItemStack(material("salt")));
		press(test, fermenter, MachineMenu.START);
		BlockPos pos = test.absolutePos(TOOL);
		// 5분을 기다리는 대신 그만큼 틱을 직접 준다
		for (int i = 0; i < 5999; i++) {
			fermenter.tick(test.getLevel());
		}
		expect(test, fermenter.getItem(RESULT).isEmpty(), "5분이 지나야 치즈가 된다");
		fermenter.tick(test.getLevel());
		expectResult(test, fermenter, material("cheese"), 1);
		expect(test, test.getLevel().getBlockEntity(pos) == fermenter, "발효통이 그대로 있어야 한다");
		test.succeed();
	}

	/** 시험용 조리법 bountiful_tests:overlapping은 첫 재료가 감자나 비트, 둘째 재료가 감자다. */
	@GameTest
	public void pinningKeepsOverlappingIngredients(final GameTestHelper test) {
		MachineBlockEntity mortar = machine(test, Tool.MORTAR);
		mortar.setItem(1, new ItemStack(Items.POTATO, 60));
		mortar.setItem(2, new ItemStack(Items.BEETROOT, 3));
		mortar.setItem(4, new ItemStack(Items.POTATO, 10));
		press(test, mortar, MachineMenu.PIN);
		expect(test, mortar.getItem(0).is(Items.BEETROOT) && mortar.getItem(0).getCount() == 3, "비트는 첫 칸으로 가야 한다: " + mortar.getItem(0));
		expect(test, mortar.getItem(1).is(Items.POTATO) && mortar.getItem(1).getCount() == 64, "감자는 둘째 칸에 모여야 한다: " + mortar.getItem(1));
		expect(test, dropped(test, Items.BEETROOT) == 0 && dropped(test, Items.POTATO) == 6, "한 칸에 넘치는 감자 6개만 떨어져야 한다: " + dropped(test, Items.POTATO));
		test.succeed();
	}

	@GameTest(maxTicks = 400)
	public void pinnedToolWorksWithHoppers(final GameTestHelper test) {
		MachineBlockEntity mortar = machine(test, Tool.MORTAR);
		mortar.setItem(2, new ItemStack(Items.WHEAT));
		press(test, mortar, MachineMenu.PIN);
		expect(test, mortar.getItem(0).is(Items.WHEAT), "고정하면 재료가 제자리로 가야 한다");
		expect(test, !mortar.canPlaceItem(0, new ItemStack(Items.CARROT)) && !mortar.canPlaceItem(1, new ItemStack(Items.WHEAT)), "고정한 요리의 재료만 제자리에 받아야 한다");
		test.setBlock(TOOL.above(), Blocks.HOPPER);
		test.setBlock(TOOL.below(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
		HopperBlockEntity in = test.getBlockEntity(TOOL.above(), HopperBlockEntity.class);
		in.setItem(0, new ItemStack(Items.CARROT));
		in.setItem(1, new ItemStack(Items.WHEAT));
		HopperBlockEntity out = test.getBlockEntity(TOOL.below(), HopperBlockEntity.class);
		test.runAfterDelay(300, () -> {
			int flour = 0;
			for (int i = 0; i < out.getContainerSize(); i++) {
				flour += out.getItem(i).is(material("wheat_flour")) ? out.getItem(i).getCount() : 0;
			}
			expect(test, flour == 2, "밀가루 2개가 아래 깔때기로 나와야 한다: " + flour);
			expect(test, in.getItem(0).is(Items.CARROT) && in.getItem(1).isEmpty(), "당근은 들어가지 않아야 한다");
			test.succeed();
		});
	}

	@GameTest
	public void progressSurvivesSaving(final GameTestHelper test) {
		MachineBlockEntity mortar = machine(test, Tool.MORTAR);
		mortar.setItem(0, new ItemStack(Items.WHEAT, 2));
		press(test, mortar, MachineMenu.START);
		for (int i = 0; i < 60; i++) {
			mortar.tick(test.getLevel());
		}
		CompoundTag saved = mortar.saveWithFullMetadata(test.getLevel().registryAccess());
		MachineBlockEntity loaded = (MachineBlockEntity)BlockEntity.loadStatic(
			test.absolutePos(TOOL), mortar.getBlockState(), saved, test.getLevel().registryAccess());
		loaded.setLevel(test.getLevel());
		for (int i = 0; i < 39; i++) {
			loaded.tick(test.getLevel());
		}
		expect(test, loaded.getItem(RESULT).isEmpty(), "저장하기 전의 시간부터 이어져야 한다");
		loaded.tick(test.getLevel());
		expectResult(test, loaded, material("wheat_flour"), 1);
		test.succeed();
	}

	@GameTest
	public void shiftClickFillsSlots(final GameTestHelper test) {
		place(test, Tool.OVEN);
		MachineBlockEntity oven = test.getBlockEntity(TOOL, MachineBlockEntity.class);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(9, new ItemStack(Items.WHEAT, 3));
		player.getInventory().setItem(10, new ItemStack(Items.COAL, 3));
		MachineMenu menu = (MachineMenu)oven.createMenu(1, player.getInventory(), player);
		menu.quickMoveStack(player, MachineBlockEntity.SIZE);
		menu.quickMoveStack(player, MachineBlockEntity.SIZE + 1);
		expect(test, oven.getItem(0).is(Items.WHEAT) && oven.getItem(FUEL).is(Items.COAL), "재료와 연료가 제 칸으로 가야 한다");
		menu.quickMoveStack(player, 0);
		expect(test, oven.getItem(0).isEmpty() && player.getInventory().countItem(Items.WHEAT) == 3, "재료를 돌려받아야 한다");
		test.succeed();
	}

	@GameTest
	public void brokenToolDropsEverything(final GameTestHelper test) {
		MachineBlockEntity mortar = machine(test, Tool.MORTAR);
		mortar.setItem(0, new ItemStack(Items.WHEAT, 4));
		test.getLevel().destroyBlock(test.absolutePos(TOOL), true);
		expect(test, dropped(test, Items.WHEAT) == 4 && dropped(test, tool("mortar")) == 1, "부수면 재료와 도구가 떨어져야 한다");
		place(test, Tool.FRYING_PAN);
		use(test, test.makeMockPlayer(GameType.SURVIVAL), new ItemStack(Items.CARROT));
		test.getLevel().destroyBlock(test.absolutePos(TOOL), true);
		expect(test, dropped(test, Items.CARROT) == 1 && dropped(test, tool("frying_pan")) == 1, "프라이팬도 재료와 함께 떨어져야 한다");
		test.succeed();
	}

	// ---- 요리법 찾기 ----

	@GameTest
	public void cookbookIsCraftedFromBookAndWheat(final GameTestHelper test) {
		crafts(test, BountifulCooking.COOKBOOK, 2, new ItemStack(Items.BOOK), new ItemStack(Items.WHEAT));
		test.succeed();
	}

	@GameTest
	public void recipesReachTheClientUnchanged(final GameTestHelper test) {
		for (RecipeHolder<?> holder : test.getLevel().recipeAccess().getRecipes()) {
			if (holder.value() instanceof CookingRecipe recipe) {
				RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), test.getLevel().registryAccess());
				CookingRecipe.SERIALIZER.streamCodec().encode(buffer, recipe);
				CookingRecipe sent = CookingRecipe.SERIALIZER.streamCodec().decode(buffer);
				expect(test, sent.tool() == recipe.tool() && sent.time() == recipe.time() && sent.result().equals(recipe.result()), holder.id() + "가 달라졌다");
				for (int i = 0; i < recipe.ingredients().size(); i++) {
					expect(test, sent.ingredients().get(i).items().toList().equals(recipe.ingredients().get(i).items().toList()), holder.id() + "의 재료가 달라졌다");
				}
			}
		}
		test.succeed();
	}

	@GameTest
	public void clickingRecipeFillsIngredients(final GameTestHelper test) {
		MachineBlockEntity mortar = machine(test, Tool.MORTAR);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		mortar.setItem(0, new ItemStack(Items.CARROT, 4));
		player.getInventory().setItem(3, new ItemStack(item("spice_route:turmeric"), 3));
		player.getInventory().setItem(20, new ItemStack(item("spice_route:cumin"), 30));
		player.getInventory().setItem(21, new ItemStack(item("spice_route:cilantro"), 4));
		fill(player, mortar, "curry_powder", false);
		expect(test, player.getInventory().countItem(Items.CARROT) == 4, "다른 재료는 가방으로 돌려줘야 한다");
		expect(test, inputCounts(mortar).equals(List.of(1, 1, 1)), "1개씩 채워야 한다: " + inputCounts(mortar));
		fill(player, mortar, "curry_powder", false);
		expect(test, inputCounts(mortar).equals(List.of(2, 2, 2)), "또 누르면 1개씩 더해야 한다: " + inputCounts(mortar));
		fill(player, mortar, "curry_powder", true);
		expect(test, inputCounts(mortar).equals(List.of(3, 3, 3)), "가진 만큼 똑같이 채워야 한다: " + inputCounts(mortar));
		expect(test, player.getInventory().countItem(item("spice_route:cumin")) == 27 && player.getInventory().countItem(item("spice_route:turmeric")) == 0, "넣은 만큼 가방에서 빠져야 한다");
		fill(player, mortar, "curry_powder", true);
		expect(test, inputCounts(mortar).equals(List.of(3, 3, 3)), "모자라면 더 넣지 않아야 한다");
		// 요리법대로 넣었으므로 바로 시작할 수 있어야 한다
		press(test, mortar, MachineMenu.START);
		for (int i = 0; i < 101; i++) {
			mortar.tick(test.getLevel());
		}
		expectResult(test, mortar, material("curry_powder"), 2);
		test.succeed();
	}

	@GameTest
	public void fillingAllAtOnceTakesEverything(final GameTestHelper test) {
		MachineBlockEntity mortar = machine(test, Tool.MORTAR);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(0, new ItemStack(Items.WHEAT, 64));
		player.getInventory().setItem(1, new ItemStack(Items.WHEAT, 10));
		fill(player, mortar, "wheat_flour", true);
		expect(test, inputCounts(mortar).equals(List.of(64)) && player.getInventory().countItem(Items.WHEAT) == 10, "한 칸에 들어가는 만큼 채워야 한다: " + inputCounts(mortar));
		test.succeed();
	}

	@GameTest
	public void fillingSplitIngredientsMakesNothingExtra(final GameTestHelper test) {
		MachineBlockEntity mortar = machine(test, Tool.MORTAR);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		mortar.setItem(0, new ItemStack(Items.WHEAT, 64));
		mortar.setItem(1, new ItemStack(Items.WHEAT, 5));
		mortar.setItem(3, new ItemStack(Items.WHEAT, 2));
		player.getInventory().setItem(0, new ItemStack(Items.WHEAT, 10));
		fill(player, mortar, "wheat_flour", false);
		expect(test, inputCounts(mortar).equals(List.of(64, 5, 3)) && player.getInventory().countItem(Items.WHEAT) == 9, "가방에서 뺀 1개만 더해야 한다: " + inputCounts(mortar));
		fill(player, mortar, "wheat_flour", true);
		expect(test, inputCounts(mortar).equals(List.of(64, 5, 12)) && player.getInventory().countItem(Items.WHEAT) == 0, "가방에서 뺀 만큼만 더해야 한다: " + inputCounts(mortar));
		test.succeed();
	}

	@GameTest
	public void fillingUsesPlentifulItemsAndRefusesWrongOnes(final GameTestHelper test) {
		MachineBlockEntity fermenter = machine(test, Tool.FERMENTER);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(0, new ItemStack(Items.COD));
		player.getInventory().setItem(1, new ItemStack(Items.SALMON, 5));
		player.getInventory().setItem(3, new ItemStack(material("salt"), 5));
		fill(player, fermenter, "wheat_flour", false);
		fill(player, fermenter, "cheese", false);
		expect(test, inputCounts(fermenter).isEmpty(), "다른 도구의 요리나 재료가 없는 요리는 채우지 않아야 한다");
		fill(player, fermenter, "fish_sauce", false);
		expect(test, fermenter.getItem(0).is(Items.SALMON), "여러 생선 가운데 많이 가진 것을 써야 한다");
		press(test, fermenter, MachineMenu.PIN);
		player.getInventory().setItem(2, new ItemStack(Items.MILK_BUCKET));
		fill(player, fermenter, "cheese", false);
		expect(test, fermenter.getItem(0).is(Items.SALMON) && player.getInventory().countItem(Items.MILK_BUCKET) == 1, "고정한 도구는 다른 요리로 바뀌지 않아야 한다");
		fill(player, fermenter, "fish_sauce", true);
		expect(test, fermenter.getItem(0).getCount() == 5, "고정한 요리는 더 채울 수 있어야 한다");
		test.succeed();
	}

	private static void fill(final Player player, final MachineBlockEntity machine, final String recipe, final boolean many) {
		((MachineMenu)machine.createMenu(1, player.getInventory(), player)).fill(player, ResourceKey.create(Registries.RECIPE, BountifulCooking.id("cooking/" + recipe)), many);
	}

	private static List<Integer> inputCounts(final MachineBlockEntity machine) {
		return IntStream.range(0, MachineBlockEntity.INPUTS).mapToObj(machine::getItem).filter(stack -> !stack.isEmpty()).map(ItemStack::getCount).toList();
	}

	// ---- 먹기 ----

	@GameTest
	public void dishesFeedAndGiveTheirEffect(final GameTestHelper test) {
		int effects = 0;
		for (Map.Entry<Food, Item> entry : BountifulCooking.FOODS.entrySet()) {
			Food food = entry.getKey();
			Player player = test.makeMockPlayer(GameType.SURVIVAL);
			player.getFoodData().setFoodLevel(0);
			if (!food.isDish()) {
				expect(test, !entry.getValue().getDefaultInstance().has(DataComponents.FOOD), food.id() + "는 먹을 수 없어야 한다");
				continue;
			}
			consume(test, player, entry.getValue());
			expect(test, player.getFoodData().getFoodLevel() == food.nutrition(), food.id() + "의 배고픔이 목록과 다르다");
			int expected = 0;
			if (food.effect().isPresent()) {
				MobEffectInstance effect = player.getEffect(food.effect().get());
				expect(test, effect != null && effect.getAmplifier() == 0 && effect.getDuration() == food.seconds() * 20, food.id() + "의 효과가 목록과 다르다");
				expected++;
				effects++;
			}
			expected += food.alcohol().isPresent() ? 1 : 0;
			expect(test, player.getActiveEffects().size() == expected && player.hasEffect(Alcohol.TIPSY) == food.alcohol().isPresent(), food.id() + "가 엉뚱한 효과를 준다");
		}
		expect(test, effects == 74 + 83, "고급 요리 74가지와 술 83가지에 효과가 있어야 한다: " + effects);
		test.succeed();
	}

	@GameTest
	public void drinkingWhileTipsyRaisesTheRisk(final GameTestHelper test) {
		for (Alcohol strength : Alcohol.values()) {
			Player player = test.makeMockPlayer(GameType.SURVIVAL);
			for (int cups = 0; cups * strength.chance <= 200; cups++) {
				drink(player, strength);
				expect(test, player.getAttachedOrElse(Alcohol.CHANCE, -1) == Math.min(100, cups * strength.chance), strength + " " + (cups + 1) + "잔째의 확률이 다르다");
				expect(test, player.getEffect(Alcohol.TIPSY).getDuration() == Alcohol.TIPSY_TIME, "마실 때마다 취기가 1분이 되어야 한다");
				expect(test, cups > 0 || player.getActiveEffects().size() == 1, "첫 잔은 부작용이 없어야 한다");
				expect(test, cups * strength.chance < 100 || player.getActiveEffects().size() > 1, "확률이 100%면 반드시 탈이 나야 한다");
			}
		}
		test.succeed();
	}

	@GameTest
	public void sicknessFollowsStrengthAndChance(final GameTestHelper test) {
		// 취한 채 두 번째 잔을 마시는 일을 여러 번 되풀이한다. 표준편차의 5배까지 봐준다
		int tries = 2000;
		for (Alcohol strength : Alcohol.values()) {
			Map<Holder<MobEffect>, Integer> seen = new HashMap<>();
			int sick = 0;
			for (int i = 0; i < tries; i++) {
				Player player = test.makeMockPlayer(GameType.SURVIVAL);
				drink(player, strength);
				drink(player, strength);
				for (MobEffectInstance effect : player.getActiveEffects()) {
					if (!effect.is(Alcohol.TIPSY)) {
						seen.put(effect.getEffect(), effect.getDuration());
						sick++;
					}
				}
			}
			Map<Holder<MobEffect>, Integer> expected = switch (strength) {
				case WEAK -> Map.of(MobEffects.HUNGER, 200);
				case MEDIUM -> Map.of(MobEffects.HUNGER, 300, MobEffects.NAUSEA, 160);
				case STRONG -> Map.of(MobEffects.NAUSEA, 200, MobEffects.POISON, 80);
			};
			expect(test, seen.equals(expected), strength + "의 부작용이 규칙과 다르다: " + seen);
			double chance = strength.chance / 100.0;
			double spread = 5 * Math.sqrt(tries * chance * (1 - chance));
			expect(test, Math.abs(sick - tries * chance) < spread, strength + "의 부작용 횟수가 확률과 다르다: " + sick);
		}
		test.succeed();
	}

	@GameTest
	public void milkSobersUp(final GameTestHelper test) {
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		drink(player, Alcohol.STRONG);
		drink(player, Alcohol.STRONG);
		consume(test, player, Items.MILK_BUCKET);
		expect(test, player.getActiveEffects().isEmpty(), "우유를 마시면 취기가 없어져야 한다");
		drink(player, Alcohol.STRONG);
		expect(test, player.getActiveEffects().size() == 1 && player.getAttachedOrElse(Alcohol.CHANCE, -1) == 0, "깬 뒤의 첫 잔은 다시 안전해야 한다");
		test.succeed();
	}

	private static void drink(final Player player, final Alcohol strength) {
		new Alcohol.DrinkEffect(strength).apply(player.level(), ItemStack.EMPTY, player);
	}

	private static void consume(final GameTestHelper test, final Player player, final Item item) {
		new ItemStack(item).finishUsingItem(test.getLevel(), player);
	}

	// ---- 도우미 ----

	private static void place(final GameTestHelper test, final Tool tool) {
		test.setBlock(TOOL, BountifulCooking.TOOLS.get(tool));
	}

	private static MachineBlockEntity machine(final GameTestHelper test, final Tool tool) {
		place(test, tool);
		return test.getBlockEntity(TOOL, MachineBlockEntity.class);
	}

	private static void press(final GameTestHelper test, final MachineBlockEntity machine, final int button) {
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		machine.createMenu(1, player.getInventory(), player).clickMenuButton(player, button);
	}

	private static void use(final GameTestHelper test, final Player player, final ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos absolute = test.absolutePos(TOOL);
		test.useBlock(TOOL, player, new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
	}

	private static HandToolBlockEntity hand(final GameTestHelper test) {
		return test.getBlockEntity(TOOL, HandToolBlockEntity.class);
	}

	private static ItemStack onPan(final GameTestHelper test) {
		return hand(test).items().getFirst();
	}

	private static int dropped(final GameTestHelper test, final Item item) {
		return test.getEntities(EntityTypes.ITEM, TOOL, 4.0).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static void expectResult(final GameTestHelper test, final MachineBlockEntity machine, final Item item, final int count) {
		ItemStack result = machine.getItem(RESULT);
		expect(test, result.is(item) && result.getCount() == count, "결과가 " + item + " " + count + "개여야 한다: " + result);
	}

	private static Item material(final String name) {
		return item(BountifulCooking.ID + ":" + name);
	}

	private static Item tool(final String name) {
		return material(name);
	}

	private static Item item(final String id) {
		return BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElseThrow();
	}

	private static void expect(final GameTestHelper test, final boolean condition, final String message) {
		test.assertTrue(condition, Component.literal(message));
	}
}
