package bountifulcrops.test;

import bountifulcrops.core.FieldCropBlock;
import bountifulcrops.core.FruitLeavesBlock;
import bountifulcrops.core.MushroomCropBlock;
import bountifulcrops.core.Season;
import bountifulcrops.core.VanillaCrops;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import org.jspecify.annotations.Nullable;

/** 기후 모드와 계절 모드가 없을 때의 규칙. 작물은 어디서나 자라고, 기후와 온실은 드러나지 않는다. */
public class PlainRulesTest extends RuleTest {
	private static final List<ResourceKey<Biome>> EVERYWHERE = List.of(Biomes.PLAINS, Biomes.SNOWY_PLAINS, Biomes.JUNGLE, Biomes.DESERT, Biomes.SWAMP);

	/** 한 시험 안에서만 계절이 흐르게 하는 달력. */
	private static final class TestCalendar implements Season.Calendar {
		private @Nullable Season now;

		@Override
		public @Nullable Season seasonAt(final Level level, final BlockPos pos) {
			return this.now;
		}

		@Override
		public boolean isRunning() {
			return this.now != null;
		}
	}

	private static final TestCalendar CALENDAR = new TestCalendar();

	private static void in(final Season season, final Runnable action) {
		Season.setCalendar(CALENDAR);
		CALENDAR.now = season;
		try {
			action.run();
		} finally {
			CALENDAR.now = null;
		}
	}

	@GameTest
	public void everyFieldCropGrowsAnywhere(final GameTestHelper test) {
		List<Block> crops = BuiltInRegistries.BLOCK.stream().filter(block -> block.getClass() == FieldCropBlock.class).toList();
		expect(test, crops.size() > 80, "밭작물이 " + crops.size() + "종뿐이다");
		for (ResourceKey<Biome> biome : EVERYWHERE) {
			farm(test, biome);
			for (Block crop : crops) {
				expectGrown(test, crop);
			}
		}
		test.succeed();
	}

	private static void expectGrown(final GameTestHelper test, final Block crop) {
		test.setBlock(CROP, crop);
		tick(test, CROP);
		test.assertBlockPresent(crop, CROP);
		expect(test, age(test, CROP) == 7, crop + " 나이가 " + age(test, CROP));
	}

	@GameTest
	public void otherPlantsGrowAnywhere(final GameTestHelper test) {
		// 습지의 벼, 온대의 포도, 더운 곳의 망고를 사막과 눈밭에서 키운다
		for (ResourceKey<Biome> biome : List.of(Biomes.DESERT, Biomes.SNOWY_PLAINS)) {
			biome(test, biome);
			test.setBlock(SOIL, Blocks.DIRT);
			Direction.Plane.HORIZONTAL.forEach(side -> test.setBlock(CROP.relative(side), Blocks.DIRT));
			test.setBlock(CROP, Blocks.WATER);
			expectGrown(test, block("rice_crop"));

			test.setBlock(SOIL, Blocks.FARMLAND);
			test.setBlock(CROP.above(), block("trellis"));
			expectGrown(test, block("grape_crop"));

			test.setBlock(CROP.above(), Blocks.AIR);
			test.setBlock(CROP, block("mango_leaves").defaultBlockState().setValue(LeavesBlock.DISTANCE, 1));
			test.setBlock(SOIL, Blocks.AIR);
			boolean bears = false;
			// 잎은 자리에 따라 3개 중 1개꼴로만 열매가 열리므로 둘레의 잎도 함께 본다
			for (BlockPos leaf : BlockPos.betweenClosed(CROP.offset(-2, 0, -2), CROP.offset(2, 0, 2))) {
				test.setBlock(leaf.below(), Blocks.AIR);
				test.setBlock(leaf, block("mango_leaves").defaultBlockState().setValue(LeavesBlock.DISTANCE, 1));
				tick(test, leaf);
				bears |= test.getBlockState(leaf).getValue(FruitLeavesBlock.FRUIT) == FruitLeavesBlock.RIPE;
			}
			expect(test, bears, biome.identifier() + "의 망고나무에 열매가 열리지 않는다");
		}
		test.succeed();
	}

	@GameTest(skyAccess = true)
	public void saplingsGrowAnywhere(final GameTestHelper test) {
		biome(test, Biomes.SNOWY_PLAINS);
		test.setBlock(SOIL, Blocks.GRASS_BLOCK);
		Block sapling = block("mango_sapling");
		test.setBlock(CROP, sapling);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		for (int i = 0; i < 100 && test.getBlockState(CROP).is(sapling); i++) {
			use(test, player, Items.BONE_MEAL, CROP);
		}
		expect(test, test.getBlockState(CROP).is(BlockTags.LOGS), "눈밭의 망고 묘목이 나무로 자라지 않았다");
		test.succeed();
	}

	@GameTest(maxTicks = 60)
	public void mushroomsOnlyNeedDark(final GameTestHelper test) {
		test.setBlock(SOIL, Blocks.OAK_LOG);
		test.setBlock(CROP, block("shiitake_crop"));
		biome(test, Biomes.DESERT);
		tick(test, CROP);
		expect(test, test.getBlockState(CROP).getValue(MushroomCropBlock.AGE) == 0, "밝은 곳에서는 버섯이 자라지 않아야 한다");
		for (Direction side : Direction.values()) {
			if (side != Direction.DOWN) {
				test.setBlock(CROP.relative(side), Blocks.STONE);
			}
		}
		// 빛이 다시 계산될 때까지 기다린다
		test.runAfterDelay(20, () -> {
			biome(test, Biomes.DESERT);
			tick(test, CROP);
			int age = test.getBlockState(CROP).getValue(MushroomCropBlock.AGE);
			expect(test, age == MushroomCropBlock.MAX_AGE, "어두우면 사막에서도 다 자라야 하는데 나이가 " + age);
			test.succeed();
		});
	}

	@GameTest
	public void nothingMentionsClimate(final GameTestHelper test) {
		for (Item item : BuiltInRegistries.ITEM) {
			Identifier id = BuiltInRegistries.ITEM.getKey(item);
			if (OurMods.has(id.getNamespace()) && !id.getPath().equals("greenhouse")) {
				expect(test, tooltip(test, item).isEmpty(), id + "의 설명: " + tooltip(test, item));
			}
		}
		var recipes = test.getLevel().getServer().getRecipeManager();
		expect(test, recipes.byKey(recipe("trellis")).isPresent(), "덩굴 작물이 있으므로 지지대를 만들 수 있어야 한다");
		expect(test, recipes.byKey(recipe("greenhouse")).isEmpty(), "쓸모없는 온실 블록은 만들 수 없어야 한다");
		test.succeed();
	}

	private static ResourceKey<Recipe<?>> recipe(final String name) {
		return ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(OurMods.id("core"), name));
	}

	@GameTest
	public void vanillaRulesIgnoreClimate(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		farm(test, Biomes.JUNGLE);
		test.setBlock(CROP, Blocks.WHEAT);
		level.getGameRules().set(VanillaCrops.ENABLED, true, level.getServer());
		try {
			expect(test, !VanillaCrops.isBlocked(level, test.absolutePos(CROP), Blocks.WHEAT.defaultBlockState()), "기후 모드가 없으면 밀은 정글에서도 자라야 한다");
		} finally {
			level.getGameRules().set(VanillaCrops.ENABLED, false, level.getServer());
		}
		test.succeed();
	}

	/** 계절 모드만 있으면, 열대 작물은 사계절이 있는 곳에서 우기 대신 여름과 가을에, 건기 대신 겨울과 봄에 자란다. 다른 작물은 열대에서 그 반대다. */
	@GameTest
	public void seasonsWorkWithoutClimate(final GameTestHelper test) {
		farm(test, Biomes.PLAINS);
		expectIn(test, "ginger_crop", Season.SUMMER, "grows");
		expectIn(test, "ginger_crop", Season.AUTUMN, "grows");
		expectIn(test, "ginger_crop", Season.SPRING, "waits");
		expectIn(test, "ginger_crop", Season.WINTER, "withers");
		expectIn(test, "sesame_crop", Season.SPRING, "grows");
		expectIn(test, "sesame_crop", Season.WINTER, "grows");
		expectIn(test, "sesame_crop", Season.SUMMER, "waits");
		expectIn(test, "strawberry_crop", Season.SPRING, "grows");
		expectIn(test, "strawberry_crop", Season.WINTER, "withers");
		farm(test, Biomes.JUNGLE);
		expectIn(test, "strawberry_crop", Season.DRY, "grows");
		expectIn(test, "strawberry_crop", Season.RAINY, "waits");
		expectIn(test, "ginger_crop", Season.RAINY, "grows");
		expectIn(test, "ginger_crop", Season.DRY, "withers");
		in(Season.SPRING, () -> {
			expectTooltip(test, "ginger", "season=[summer, autumn]", "tropics=[rainy]");
			expectTooltip(test, "strawberry_seeds", "season=[spring]", "tropics=[dry]");
			expectTooltip(test, "mango_sapling", "fruit_season=[spring, winter]", "tropics=[dry]");
		});
		test.succeed();
	}

	private static void expectTooltip(final GameTestHelper test, final String name, final String... lines) {
		List<String> expected = List.of(lines).stream().map(line -> "tooltip." + OurMods.id("core") + "." + line).toList();
		expect(test, tooltip(test, item(name)).equals(expected), name + "의 설명: " + tooltip(test, item(name)));
	}

	private static void expectIn(final GameTestHelper test, final String crop, final Season season, final String expected) {
		test.setBlock(SOIL, Blocks.FARMLAND);
		test.setBlock(CROP, block(crop));
		in(season, () -> tick(test, CROP));
		String found = test.getBlockState(CROP).is(block("withered_crop")) ? "withers" : age(test, CROP) == 7 ? "grows" : age(test, CROP) == 0 ? "waits" : "?";
		expect(test, found.equals(expected), season + "의 " + crop + ": " + found);
	}
}
