package bountifulcrops.test;

import bountifulcrops.core.CropTrades;
import bountifulcrops.core.FruitLeavesBlock;
import bountifulcrops.core.MushroomCropBlock;
import bountifulcrops.core.TrellisCropBlock;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.item.trading.TradeSet;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.RarityFilter;

/** 확정한 164종 전부가 등록되고, 자라고, 수확되고, 야생에 나고, 거래되는지 하나씩 확인한다. */
public class AllCropsRulesTest extends RuleTest {
	private static final Map<String, Integer> CROPS_IN_MOD = Map.of("fruits", 55, "vegetables", 49, "grains", 11, "herbs", 30, "mushrooms", 11, "others", 8);
	/** 기후마다 맞는 바이옴과 맞지 않는 바이옴. */
	private static final Map<String, List<ResourceKey<Biome>>> BIOMES = Map.of(
		"temperate", List.of(Biomes.PLAINS, Biomes.DESERT),
		"cold", List.of(Biomes.TAIGA, Biomes.DESERT),
		"hot", List.of(Biomes.JUNGLE, Biomes.PLAINS),
		"dry", List.of(Biomes.DESERT, Biomes.PLAINS),
		"wet", List.of(Biomes.SWAMP, Biomes.PLAINS)
	);

	/** 시루에서 기르는 것과 거기 넣는 작물. 농부는 그 작물의 기후를 따라 산다. */
	private static final Map<String, String> SPROUTS = Map.of(
		"soybean_sprouts", "soybean", "mung_bean_sprouts", "mung_bean", "barley_malt", "barley", "daikon_sprouts", "daikon", "buckwheat_sprouts", "buckwheat"
	);

	private record Crop(String modId, String id, String kind, String climate, boolean regrows, boolean separateSeed, float slowness, Item fruit) {
		Block block(final String suffix) {
			return BuiltInRegistries.BLOCK.getOptional(this.key(this.id + suffix)).orElseThrow(() -> new IllegalStateException(this.id + suffix + " 없음"));
		}

		Identifier key(final String path) {
			return Identifier.fromNamespaceAndPath(this.modId, path);
		}

		int least() {
			return this.slowness > 1 ? 3 : this.slowness < 1 ? 1 : 2;
		}
	}

	private static List<Crop> crops() {
		List<Crop> crops = new ArrayList<>();
		CROPS_IN_MOD.forEach((folder, count) -> {
			String modId = OurMods.id(folder);
			Path path = FabricLoader.getInstance().getModContainer(modId).orElseThrow().findPath(modId + ".crops.json").orElseThrow();
			try {
				for (JsonElement element : JsonParser.parseString(Files.readString(path)).getAsJsonArray()) {
					JsonObject crop = element.getAsJsonObject();
					crops.add(new Crop(
						modId,
						crop.get("id").getAsString(),
						crop.get("kind").getAsString(),
						crop.get("climate").getAsString(),
						crop.get("regrows").getAsBoolean(),
						crop.get("separate_seed").getAsBoolean(),
						crop.get("slowness").getAsFloat(),
						BuiltInRegistries.ITEM.getOptional(Identifier.parse(crop.get("fruit").getAsString())).orElseThrow()
					));
				}
			} catch (IOException e) {
				throw new IllegalStateException(e);
			}
		});
		return crops;
	}

	@GameTest
	public void farmersHarvestAndReplantEveryFieldCrop(final GameTestHelper test) {
		int replanted = 0;
		for (Crop crop : crops()) {
			boolean field = crop.kind().equals("field");
			if (!crop.kind().equals("tree")) {
				boolean plantable = new ItemStack(crop.block("_crop")).is(ItemTags.VILLAGER_PLANTABLE_SEEDS);
				expect(test, plantable == field, crop.id() + "의 씨앗을 농부가 심는지: " + plantable);
			}
			if (!field) {
				continue;
			}
			farm(test, BIOMES.get(crop.climate()).getFirst());
			Block block = crop.block("_crop");
			test.setBlock(CROP, block.defaultBlockState().setValue(CropBlock.AGE, 7));
			letFarmerWork(test, CROP);
			BlockState left = test.getBlockState(CROP);
			expect(test, left.is(block) && left.getValue(CropBlock.AGE) == (crop.regrows() ? 4 : 0), crop.id() + "을 거둔 자리: " + left);
			expect(test, drops(test, crop.fruit()) >= crop.least(), crop.id() + "의 수확물이 모자라다: " + drops(test, crop.fruit()));
			test.killAllEntities();
			replanted++;
		}
		expect(test, replanted == 93, "밭작물이 93종이어야 하는데 " + replanted);
		test.succeed();
	}

	@GameTest
	public void farmersKeepEveryTrellisCrop(final GameTestHelper test) {
		int kept = 0;
		for (Crop crop : crops()) {
			if (!crop.kind().equals("trellis")) {
				continue;
			}
			farm(test, BIOMES.get(crop.climate()).getFirst());
			BlockState ripe = crop.block("_crop").defaultBlockState().setValue(CropBlock.AGE, 7);
			test.setBlock(CROP.above(), Blocks.AIR);
			test.setBlock(CROP, ripe);
			test.setBlock(CROP.above(), ripe.setValue(TrellisCropBlock.HALF, DoubleBlockHalf.UPPER));
			letFarmerWork(test, CROP);
			for (BlockPos half : List.of(CROP, CROP.above())) {
				BlockState left = test.getBlockState(half);
				expect(test, left.is(ripe.getBlock()) && left.getValue(CropBlock.AGE) == 4, crop.id() + "을 거둔 자리: " + left);
			}
			expect(test, drops(test, crop.fruit()) >= crop.least(), crop.id() + "의 수확물이 모자라다: " + drops(test, crop.fruit()));
			expect(test, drops(test, item("trellis")) == 0, crop.id() + "의 지지대가 떨어졌다");
			test.killAllEntities();
			kept++;
		}
		expect(test, kept == 7, "덩굴이 7종이어야 하는데 " + kept);
		test.succeed();
	}

	@GameTest
	public void farmersLeaveEveryWaterCrop(final GameTestHelper test) {
		int left = 0;
		for (Crop crop : crops()) {
			if (!crop.kind().equals("water")) {
				continue;
			}
			farm(test, BIOMES.get(crop.climate()).getFirst());
			BlockState ripe = crop.block("_crop").defaultBlockState().setValue(CropBlock.AGE, 7);
			test.setBlock(CROP, ripe);
			letFarmerWork(test, CROP);
			expect(test, test.getBlockState(CROP).equals(ripe), "농부가 " + crop.id() + "을 건드렸다: " + test.getBlockState(CROP));
			test.setBlock(CROP, Blocks.AIR);
			left++;
		}
		expect(test, left == 5, "물 작물이 5종이어야 하는데 " + left);
		test.succeed();
	}

	@GameTest
	public void waterWashesAwayEverythingButWaterCrops(final GameTestHelper test) {
		for (Crop crop : crops()) {
			if (crop.kind().equals("tree")) {
				expect(test, crop.block("_fruit").defaultBlockState().is(BlockTags.WASHED_AWAY_BY_FLUIDS), crop.id() + " 열매가 물에 쓸려야 한다");
				continue;
			}
			boolean washed = !crop.kind().equals("water");
			for (Block plant : List.of(crop.block("_crop"), BuiltInRegistries.BLOCK.getValue(crop.key("wild_" + crop.id())))) {
				expect(test, plant.defaultBlockState().is(BlockTags.WASHED_AWAY_BY_FLUIDS) == washed, plant + "이 물에 쓸리는지");
			}
		}
		test.succeed();
	}

	@GameTest
	public void everyConfirmedCropExists(final GameTestHelper test) {
		CROPS_IN_MOD.forEach((folder, count) -> {
			long found = crops().stream().filter(crop -> crop.modId().equals(OurMods.id(folder))).count();
			expect(test, found == count, folder + "에 " + count + "종이 있어야 하는데 " + found + "종");
		});
		test.succeed();
	}

	@GameTest
	public void everyPlantGrowsAndIsHarvested(final GameTestHelper test) {
		for (Crop crop : crops()) {
			if (crop.kind().equals("tree") || crop.kind().equals("mushroom")) {
				continue;
			}
			List<ResourceKey<Biome>> biomes = BIOMES.get(crop.climate());
			boolean water = crop.kind().equals("water");
			BlockState planted = crop.block("_crop").defaultBlockState();
			clear(test);
			if (water) {
				test.setBlock(SOIL, Blocks.DIRT);
				Direction.Plane.HORIZONTAL.forEach(side -> test.setBlock(CROP.relative(side), Blocks.DIRT));
				test.setBlock(CROP, Blocks.WATER);
			} else {
				test.setBlock(SOIL, Blocks.FARMLAND);
			}
			if (crop.kind().equals("trellis")) {
				test.setBlock(CROP.above(), block("trellis"));
			}
			expect(test, planted.canSurvive(test.getLevel(), test.absolutePos(CROP)), crop.id() + "을(를) 심을 수 없다");
			test.setBlock(CROP, planted);

			biome(test, biomes.get(1));
			tick(test, CROP);
			test.assertBlockPresent(water ? Blocks.WATER : block(crop.kind().equals("trellis") ? "trellis" : "withered_crop"), CROP);
			test.setBlock(CROP, planted);
			biome(test, biomes.get(0));
			tick(test, CROP);
			expect(test, age(test, CROP) == CropBlock.MAX_AGE, crop.id() + "이(가) 다 자라지 않았다: " + age(test, CROP));

			test.useBlock(CROP);
			expectHarvest(test, crop, crop.separateSeed() || crop.regrows() ? 0 : 1);
			if (crop.separateSeed() && !crop.regrows()) {
				expect(test, drops(test, item(crop.id() + "_seeds")) >= 1, crop.id() + "은(는) 다시 심을 씨앗이 1개는 나와야 한다");
			}
			if (crop.regrows()) {
				test.assertBlockPresent(planted.getBlock(), CROP);
			} else {
				test.assertBlockPresent(water ? Blocks.WATER : Blocks.AIR, CROP);
			}
		}
		clear(test);
		test.succeed();
	}

	/** 계절 모드가 없으면 기후만 보여준다. */
	@GameTest
	public void everySeedShowsItsClimate(final GameTestHelper test) {
		for (Crop crop : crops()) {
			String suffix = crop.kind().equals("tree") ? "_sapling" : crop.kind().equals("mushroom") ? "_spawn" : crop.separateSeed() ? "_seeds" : "";
			List<String> shown = tooltip(test, item(crop.id() + suffix));
			expect(test, shown.contains("tooltip.shared_soil.climate=[" + crop.climate() + "]"), crop.id() + "의 설명에 기후가 없다: " + shown);
			expect(test, shown.stream().noneMatch(line -> line.contains("season")), crop.id() + "의 설명에 제철이 나온다: " + shown);
		}
		test.succeed();
	}

	@GameTest
	public void everyMushroomIsHarvested(final GameTestHelper test) {
		for (Crop crop : crops()) {
			if (crop.kind().equals("mushroom")) {
				clear(test);
				test.setBlock(SOIL, Blocks.OAK_LOG);
				test.setBlock(CROP, crop.block("_crop").defaultBlockState().setValue(MushroomCropBlock.AGE, MushroomCropBlock.MAX_AGE));
				test.useBlock(CROP);
				expectHarvest(test, crop, 0);
				test.assertBlockPresent(crop.block("_crop"), CROP);
			}
		}
		clear(test);
		test.succeed();
	}

	/** 수확량을 확인한다. 수확물을 그대로 심는 작물은 다시 심을 몫이 더 나온다. */
	private static void expectHarvest(final GameTestHelper test, final Crop crop, final int seedBack) {
		int amount = drops(test, crop.fruit());
		int least = crop.least();
		int most = least == 3 ? 6 : least + 2;
		// 다시 열리는 작물은 가끔 심을 것이 하나 더 나온다
		int extra = crop.regrows() && !crop.separateSeed() ? 1 : 0;
		expect(test, amount >= least + seedBack && amount <= most + seedBack + extra, crop.id() + " 수확량이 " + amount + "개");
	}

	@GameTest
	public void everyTreeGrowsAndBearsFruit(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		for (Crop crop : crops()) {
			if (!crop.kind().equals("tree")) {
				continue;
			}
			clear(test);
			test.setBlock(SOIL, crop.climate().equals("dry") ? Blocks.SAND : Blocks.DIRT);
			test.setBlock(CROP, crop.block("_sapling"));
			biome(test, BIOMES.get(crop.climate()).get(1));
			boneMealSapling(test, crop.block("_sapling"));
			test.assertBlockPresent(crop.block("_sapling"), CROP);
			biome(test, BIOMES.get(crop.climate()).get(0));
			boneMealSapling(test, crop.block("_sapling"));
			expect(test, test.getBlockState(CROP).is(BlockTags.LOGS), crop.id() + " 묘목이 나무로 자라지 않았다");

			FruitLeavesBlock leaves = (FruitLeavesBlock)crop.block("_fruit_leaves");
			BlockPos bearing = null;
			int plain = 0;
			for (BlockPos pos : BlockPos.betweenClosed(CROP.offset(-5, 0, -5), CROP.offset(5, 14, 5))) {
				BlockState state = test.getBlockState(pos);
				if (state.is(BlockTags.LEAVES)) {
					expect(test, state.getValue(LeavesBlock.DISTANCE) < LeavesBlock.DECAY_DISTANCE, crop.id() + " 잎이 통나무에서 너무 멀어 시든다");
				}
				if (state.is(leaves)) {
					expect(test, leaves.isConnectedToLog(level, test.absolutePos(pos)), crop.id() + "의 열매 맺는 잎이 원목과 이어지지 않았다");
					bearing = pos.immutable();
				} else if (state.is(crop.block("_leaves"))) {
					plain++;
				}
			}
			expect(test, bearing != null && plain > 0, crop.id() + " 나무에 두 가지 잎이 섞여야 한다");
			test.setBlock(bearing.below(), Blocks.AIR);
			bearFruit(test, bearing);
			expect(test, isRipe(test, bearing), crop.id() + " 열매가 익지 않았다");
			BlockPos ripe = bearing.below();
			clearItems(test);
			test.useBlock(ripe);
			// 높은 가지에서 떨어진 것까지 센다
			int amount = test.getEntities(EntityTypes.ITEM, CROP, 16.0).stream().map(ItemEntity::getItem).filter(stack -> stack.is(crop.fruit())).mapToInt(ItemStack::getCount).sum();
			expect(test, amount >= 1 && amount <= 2, crop.id() + " 열매가 " + amount + "개");
		}
		clear(test);
		test.succeed();
	}

	/** 나무를 잇달아 세우고 지우면 밝기 계산이 늦으므로, 밝기를 보지 않는 뼛가루로 키운다. */
	private static void boneMealSapling(final GameTestHelper test, final Block sapling) {
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		for (int i = 0; i < 100 && test.getBlockState(CROP).is(sapling); i++) {
			use(test, player, Items.BONE_MEAL, CROP);
		}
	}

	@GameTest
	public void everyCropIsWildInItsClimateOnly(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		for (Crop crop : crops()) {
			List<ResourceKey<Biome>> biomes = BIOMES.get(crop.climate());
			Identifier wild = crop.key("wild_" + crop.id());
			expect(test, hasWild(test, biomes.get(0), wild) && !hasWild(test, biomes.get(1), wild), crop.id() + "의 야생 바이옴이 기후와 다르다");
			if (!crop.kind().equals("tree") && !crop.kind().equals("water")) {
				test.setBlock(SOIL, Blocks.SAND);
				boolean onSand = BuiltInRegistries.BLOCK.getValue(wild).defaultBlockState().canSurvive(level, test.absolutePos(CROP));
				expect(test, onSand == crop.climate().equals("dry"), crop.id() + ": 모래에는 건조 기후 작물만 나야 한다");
			}
		}
		test.succeed();
	}

	/** 작물이 많아도 풍경을 덮지 않도록, 한 바이옴에서 야생 무리가 나오는 청크의 비율을 제한한다. 물속의 해초와 땅속의 암염은 세지 않는다. */
	@GameTest
	public void wildCropsStaySparse(final GameTestHelper test) {
		Set<String> mods = crops().stream().map(Crop::modId).collect(Collectors.toSet());
		var registry = test.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		StringBuilder report = new StringBuilder();
		for (Holder.Reference<Biome> biome : registry.listElements().toList()) {
			double perChunk = 0;
			for (var step : biome.value().getGenerationSettings().features()) {
				for (Holder<PlacedFeature> feature : step) {
					if (mods.contains(feature.unwrapKey().orElseThrow().identifier().getNamespace())) {
						for (PlacementModifier modifier : feature.value().placement()) {
							if (modifier instanceof RarityFilter rarity) {
								perChunk += 1.0 / rarity.chance();
							}
						}
					}
				}
			}
			if (perChunk > 0) {
				report.append(String.format("%s=%.2f ", biome.key().identifier().getPath(), perChunk));
			}
			expect(test, perChunk < 0.3, biome.key().identifier() + "에 야생 작물이 너무 많다: 청크당 " + perChunk);
		}
		System.out.println("[야생 밀도] " + report);
		test.succeed();
	}

	/** 바이옴마다 순서가 어긋나면 새 월드를 만들다 게임이 멈춘다. */
	@GameTest
	public void wildCropsKeepOneOrderAcrossBiomes(final GameTestHelper test) {
		var biomes = test.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).listElements().filter(biome -> biome.is(net.minecraft.tags.BiomeTags.IS_OVERWORLD)).toList();
		expect(test, biomes.size() > 50, "오버월드 바이옴을 찾지 못했다");
		FeatureSorter.buildFeaturesPerStep(biomes, biome -> biome.value().getGenerationSettings().features(), true);
		test.succeed();
	}

	/** 야생 나무와 작물을 월드 생성과 같은 방법으로 놓아 본다. */
	@GameTest(skyAccess = true)
	public void everyWildFeaturePlaces(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		var features = level.registryAccess().lookupOrThrow(Registries.FEATURE);
		RandomSource random = RandomSource.create(7);
		List<Crop> crops = new ArrayList<>(crops());
		// 나무는 키와 모양이 매번 다르므로 여러 번 세워 본다
		for (int i = 0; i < 8; i++) {
			crops().stream().filter(crop -> crop.kind().equals("tree")).forEach(crops::add);
		}
		for (Crop crop : crops) {
			clear(test);
			boolean water = crop.kind().equals("water");
			boolean tree = crop.kind().equals("tree");
			test.setBlock(SOIL, water ? Blocks.DIRT : crop.climate().equals("dry") ? Blocks.SAND : Blocks.GRASS_BLOCK);
			if (water) {
				Direction.Plane.HORIZONTAL.forEach(side -> test.setBlock(CROP.relative(side), Blocks.DIRT));
				test.setBlock(CROP, Blocks.WATER);
			}
			var feature = features.getOrThrow(ResourceKey.create(Registries.FEATURE, crop.key(tree ? crop.id() + "_tree" : "wild_" + crop.id())));
			boolean placed = feature.value().place(level, level.getChunkSource().getGenerator(), random, test.absolutePos(CROP));
			BlockState result = test.getBlockState(CROP);
			expect(test, placed && (tree ? result.is(BlockTags.LOGS) : result.is(BuiltInRegistries.BLOCK.getValue(crop.key("wild_" + crop.id())))), "야생 " + crop.id() + "이(가) 놓이지 않았다");
		}
		clear(test);
		test.succeed();
	}

	@GameTest
	public void fibersDyesAndSugarAreCrafted(final GameTestHelper test) {
		Map<String, Item> results = Map.of(
			"cotton", Items.STRING, "flax", Items.STRING, "ramie", Items.STRING, "jute", Items.STRING,
			"indigo", BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace("blue_dye")), "sugar_beet", Items.SUGAR, "stevia", Items.SUGAR
		);
		results.forEach((crop, result) -> {
			CraftingInput input = CraftingInput.of(1, 1, List.of(new ItemStack(item(crop))));
			ItemStack made = test.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, test.getLevel()).map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
			expect(test, made.is(result) && made.getCount() == 1, crop + "(으)로 만든 것이 " + made);
		});
		test.succeed();
	}

	/** 농부의 옷차림마다 거래하는 작물의 기후. */
	private static final Map<ResourceKey<VillagerType>, List<String>> FARMER_CLIMATES = Map.of(
		VillagerType.PLAINS, List.of("temperate"),
		VillagerType.TAIGA, List.of("cold"),
		VillagerType.SNOW, List.of("cold"),
		VillagerType.JUNGLE, List.of("hot"),
		VillagerType.DESERT, List.of("dry"),
		VillagerType.SAVANNA, List.of("hot", "dry"),
		VillagerType.SWAMP, List.of("wet")
	);

	@GameTest
	public void farmersTradeCropsOfTheirClimate(final GameTestHelper test) {
		Map<Item, String> climates = new HashMap<>();
		for (Crop crop : crops()) {
			climates.put(crop.fruit(), crop.climate());
			for (String suffix : List.of("_seeds", "_spawn", "_sapling")) {
				BuiltInRegistries.ITEM.getOptional(crop.key(crop.id() + suffix)).ifPresent(item -> climates.put(item, crop.climate()));
			}
		}
		SPROUTS.forEach((sprouts, bean) -> climates.put(item(sprouts), climates.get(item(bean))));
		FARMER_CLIMATES.forEach((clothes, allowed) -> {
			for (int level = 1; level <= 5; level++) {
				Villager farmer = test.spawn(EntityTypes.VILLAGER, CROP);
				farmer.setVillagerData(farmer.getVillagerData().withType(test.getLevel().registryAccess(), clothes).withProfession(test.getLevel().registryAccess(), VillagerProfession.FARMER).withLevel(level));
				List<MerchantOffer> offers = farmer.getOffers();
				String who = clothes.identifier().getPath() + " 농부 " + level + "레벨";
				expect(test, offers.size() == 6, who + "의 거래가 바닐라 2개와 작물 4개여야 하는데 모두 " + offers.size() + "개");
				// 작물 거래는 바닐라 거래 뒤에 붙는다
				for (MerchantOffer offer : offers.subList(2, 6)) {
					boolean buys = climates.containsKey(offer.getCostA().getItem());
					ItemStack crop = buys ? offer.getCostA() : offer.getResult();
					expect(test, allowed.contains(climates.get(crop.getItem())), who + "이 다른 기후의 " + crop + " 거래");
					expectMoney(test, offer, buys, who);
					expect(test, buys || soldAs(offer, 1), who + "이 1개씩 팔아야 하는데 " + offer.getResult());
					expect(test, offer.take(offer.getCostA().copy(), ItemStack.EMPTY), who + "과 " + crop + " 거래가 되지 않음");
				}
				farmer.discard();
			}
		});
		test.succeed();
	}

	/** 농부의 무작위 거래 후보에 164종이 빠짐없이 들어 있는지 본다. */
	@GameTest
	public void everyCropIsBoughtAndSold(final GameTestHelper test) {
		Registry<TradeSet> sets = test.getLevel().registryAccess().lookupOrThrow(Registries.TRADE_SET);
		Set<Identifier> trades = new HashSet<>();
		FARMER_CLIMATES.keySet().forEach(clothes -> {
			for (int level = 1; level <= 5; level++) {
				TradeSet set = sets.getValueOrThrow(CropTrades.farmer(test.getLevel().registryAccess().getOrThrow(clothes), level));
				set.trades().forEach(trade -> trades.add(trade.unwrapKey().orElseThrow().identifier()));
			}
		});
		for (Crop crop : crops()) {
			expect(test, trades.contains(crop.key("farmer/" + crop.id() + "_emerald")), crop.id() + "을(를) 사는 농부가 없음");
			expect(test, trades.contains(crop.key("farmer/emerald_" + crop.id())), crop.id() + "의 씨앗을 파는 농부가 없음");
		}
		for (String sprouts : SPROUTS.keySet()) {
			expect(test, trades.contains(id(sprouts).withPath("farmer/" + sprouts + "_emerald")), sprouts + "을(를) 사는 농부가 없음");
		}
		test.succeed();
	}

	@GameTest
	public void onlyFarmersAndWanderingTradersTradeCrops(final GameTestHelper test) {
		Villager mason = test.spawn(EntityTypes.VILLAGER, CROP);
		mason.setVillagerData(mason.getVillagerData().withProfession(test.getLevel().registryAccess(), VillagerProfession.MASON));
		expectTrades(test, mason.getOffers(), 2, 0, "석공");
		mason.discard();
		WanderingTrader trader = test.spawn(EntityTypes.WANDERING_TRADER, CROP);
		expectTrades(test, trader.getOffers(), 9, 3, "떠돌이 상인");
		trader.getOffers().stream().filter(offer -> isOurs(offer.getResult())).forEach(offer -> {
			expectMoney(test, offer, false, "떠돌이 상인");
			expect(test, soldAs(offer, 2), "떠돌이 상인이 2개씩 팔아야 하는데 " + offer.getResult());
		});
		trader.discard();
		test.succeed();
	}

	/** 씨앗과 묘목을 정한 개수만큼 파는지 본다. 동전 모드는 묘목의 개수를 스스로 정하므로 함께 켜면 보지 않는다. */
	private static boolean soldAs(final MerchantOffer offer, final int count) {
		return FabricLoader.getInstance().isModLoaded("currency_reform") || offer.getResult().getCount() == count;
	}

	private static void expectTrades(final GameTestHelper test, final MerchantOffers offers, final int vanilla, final int crops, final String who) {
		long ours = offers.stream().filter(offer -> isOurs(offer.getResult())).count();
		expect(test, offers.size() == vanilla + crops && ours == crops, who + "의 거래가 모두 " + offers.size() + "개, 그중 모드 거래 " + ours + "개");
	}

	/**
	 * 바닐라 작물에 맞춘 값인지 본다. 동전 모드를 함께 켜면 그 모드의 규칙대로 에메랄드는 은화가 되고,
	 * 한 번에 10개 이상 사 가는 수확물은 동화 5개가 된다.
	 */
	private static void expectMoney(final GameTestHelper test, final MerchantOffer offer, final boolean buys, final String who) {
		boolean coins = FabricLoader.getInstance().isModLoaded("currency_reform");
		ItemStack money = buys ? offer.getResult() : offer.getCostA();
		ItemStack goods = buys ? offer.getCostA() : offer.getResult();
		boolean sapling = !buys && BuiltInRegistries.ITEM.getKey(goods.getItem()).getPath().endsWith("_sapling");
		String wanted = !coins ? "minecraft:emerald" : buys ? "currency_reform:copper_coin" : "currency_reform:silver_coin";
		int count = sapling || coins && buys ? 5 : 1;
		String found = BuiltInRegistries.ITEM.getKey(money.getItem()).toString();
		expect(test, found.equals(wanted) && money.getCount() == count, who + "의 " + goods + " 값이 " + wanted + " " + count + "개여야 하는데 " + money);
		if (buys && SPROUTS.containsKey(BuiltInRegistries.ITEM.getKey(goods.getItem()).getPath())) {
			expect(test, goods.getCount() == 40, "나물을 40개씩 사야 하는데 " + goods);
		} else if (buys) {
			Crop crop = crops().stream().filter(other -> other.fruit() == goods.getItem()).findFirst().orElseThrow();
			boolean easy = crop.kind().equals("field") || crop.kind().equals("tree");
			int sold = !easy ? 15 : crop.slowness() < 1 ? 20 : crop.slowness() > 1 ? 26 : 22;
			expect(test, goods.getCount() == sold, crop.id() + "을(를) " + sold + "개씩 사야 하는데 " + goods.getCount() + "개");
		}
	}

	private static boolean isOurs(final ItemStack stack) {
		return OurMods.has(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace());
	}

	private static void clear(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		for (BlockPos pos : BlockPos.betweenClosed(test.absolutePos(CROP).offset(-5, -1, -5), test.absolutePos(CROP).offset(5, 14, 5))) {
			if (!level.getBlockState(pos).isAir()) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2 | 16);
			}
		}
		clearItems(test);
	}

	private static void clearItems(final GameTestHelper test) {
		test.getEntities(EntityTypes.ITEM, CROP, 16.0).forEach(ItemEntity::discard);
	}
}
