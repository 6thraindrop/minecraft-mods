package bountifulcrops.test;

import bountifulcrops.core.BountifulCore;
import bountifulcrops.core.Growing;
import bountifulcrops.core.MushroomCropBlock;
import bountifulcrops.core.Season;
import bountifulcrops.core.TrellisCropBlock;
import bountifulcrops.core.VanillaCrops;
import bountifulcrops.seasons.BountifulSeasons;
import bountifulcrops.seasons.SeasonClock;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import net.minecraft.world.phys.Vec3;

/** 계절 모드를 함께 켰을 때의 규칙. 날짜와 날씨를 바꾸고 되돌리는 일을 한 틱 안에서 끝낸다. */
public class SeasonTest extends RuleTest {
	private static final long DAY = 24000;

	@GameTest
	public void calendarFollowsWorldTime(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		long before = level.getOverworldClockTime();
		try {
			expectDate(test, 0, Season.SPRING, 1);
			expectDate(test, 9, Season.SPRING, 10);
			expectDate(test, 10, Season.SUMMER, 1);
			expectDate(test, 39, Season.WINTER, 10);
			expectDate(test, 40, Season.SPRING, 1);
			var commands = level.getServer().getCommands();
			biome(test, Biomes.PLAINS);
			var source = level.getServer().createCommandSourceStack().withSuppressedOutput().withPosition(Vec3.atCenterOf(test.absolutePos(CROP)));
			commands.performPrefixedCommand(source, "time add 10d");
			expect(test, SeasonClock.of(level).season() == Season.SUMMER, "10일을 넘기면 여름이어야 한다");
			int[] answer = {-1};
			commands.performPrefixedCommand(source.withCallback((success, result) -> answer[0] = result), "season");
			expect(test, answer[0] == Season.SUMMER.ordinal(), "/season이 여름이라고 답해야 한다");
			biome(test, Biomes.JUNGLE);
			commands.performPrefixedCommand(source.withCallback((success, result) -> answer[0] = result), "season");
			expect(test, answer[0] == Season.RAINY.ordinal(), "정글에서는 /season이 우기라고 답해야 한다");
			biome(test, Biomes.LUSH_CAVES);
			commands.performPrefixedCommand(source.withCallback((success, result) -> answer[0] = result), "season");
			expect(test, answer[0] == -1, "무성한 동굴에서는 /season이 계절이 없다고 답해야 한다");
			level.getGameRules().set(BountifulSeasons.DAYS_PER_SEASON, 5, level.getServer());
			expectDate(test, 5, Season.SUMMER, 1);
		} finally {
			level.getGameRules().set(BountifulSeasons.DAYS_PER_SEASON, 10, level.getServer());
			setTime(level, before);
		}
		test.succeed();
	}

	@GameTest
	public void tropicsHaveRainyAndDrySeasons(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		long before = level.getOverworldClockTime();
		try {
			for (var tropical : List.of(Biomes.JUNGLE, Biomes.SAVANNA, Biomes.MANGROVE_SWAMP)) {
				biome(test, tropical);
				// 새 월드는 봄에 시작하므로 열대는 건기의 뒤쪽 절반이다
				expectSeasonHere(test, 0, new SeasonClock(Season.DRY, 11, 20));
				expectSeasonHere(test, 10, new SeasonClock(Season.RAINY, 1, 20));
				expectSeasonHere(test, 29, new SeasonClock(Season.RAINY, 20, 20));
				expectSeasonHere(test, 30, new SeasonClock(Season.DRY, 1, 20));
			}
			for (var other : List.of(Biomes.PLAINS, Biomes.TAIGA, Biomes.DESERT, Biomes.SWAMP)) {
				biome(test, other);
				expectSeasonHere(test, 30, new SeasonClock(Season.WINTER, 1, 10));
			}
		} finally {
			setTime(level, before);
		}
		test.succeed();
	}

	private static void expectSeasonHere(final GameTestHelper test, final long days, final SeasonClock expected) {
		ServerLevel level = test.getLevel();
		BlockPos here = test.absolutePos(CROP);
		setTime(level, days * DAY);
		SeasonClock now = SeasonClock.at(level, here);
		expect(test, now.equals(expected) && Season.at(level, here) == expected.season(), days + "일이 지나면 " + expected + "여야 하는데 " + now);
	}

	@GameTest
	public void tropicalCropsFollowRainyAndDrySeasons(final GameTestHelper test) {
		farm(test, Biomes.JUNGLE);
		// 생강은 우기, 깨는 건기, 카사바는 두 철 모두가 제철이다
		expectGrowth(test, "ginger_crop", Season.SUMMER, true);
		expectGrowth(test, "ginger_crop", Season.AUTUMN, true);
		expectWithered(test, "ginger_crop", Season.WINTER);
		expectWithered(test, "ginger_crop", Season.SPRING);
		expectGrowth(test, "sesame_crop", Season.SUMMER, false);
		expectGrowth(test, "sesame_crop", Season.WINTER, true);
		expectGrowth(test, "cassava_crop", Season.SUMMER, true);
		expectGrowth(test, "cassava_crop", Season.WINTER, true);
		// 건조 기후의 멜론은 사막에서는 여름에, 사바나에서는 우기 내내 자란다
		biome(test, Biomes.DESERT);
		expectGrowth(test, "muskmelon_crop", Season.SUMMER, true);
		expectGrowth(test, "muskmelon_crop", Season.AUTUMN, false);
		biome(test, Biomes.SAVANNA);
		expectGrowth(test, "muskmelon_crop", Season.AUTUMN, true);
		expectWithered(test, "muskmelon_crop", Season.WINTER);
		// 온실에서는 건기에도 자란다
		test.setBlock(ROOF, BountifulCore.GREENHOUSE);
		expectGrowth(test, "muskmelon_crop", Season.WINTER, true);
		test.succeed();
	}

	@GameTest
	public void someBiomesHaveMildWinters(final GameTestHelper test) {
		// 사막에서는 멈추기만 하고, 같은 작물이 기후가 맞지 않는 곳에서는 시든다
		farm(test, Biomes.DESERT);
		expectGrowth(test, "muskmelon_crop", Season.WINTER, false);
		biome(test, Biomes.PLAINS);
		expectWithered(test, "muskmelon_crop", Season.SUMMER);
		// 습지의 와사비는 늪의 겨울에도 자라고 찻잎은 시든다. 계절이 없는 무성한 동굴에서는 둘 다 자란다
		biome(test, Biomes.SWAMP);
		pool(test);
		expectGrowth(test, "wasabi_crop", Season.WINTER, true);
		in(test, Season.WINTER, () -> weather(test, 1, CROP));
		expect(test, test.getBlockState(CROP).is(block("wasabi_crop")), "물 작물이 있는 칸은 얼지 않아야 한다");
		expectWithered(test, "tea_leaf_crop", Season.WINTER);
		biome(test, Biomes.LUSH_CAVES);
		pool(test);
		expect(test, Season.at(test.getLevel(), test.absolutePos(CROP)) == null, "무성한 동굴에는 계절이 없어야 한다");
		expectGrowth(test, "wasabi_crop", Season.WINTER, true);
		test.setBlock(SOIL, Blocks.FARMLAND);
		expectGrowth(test, "tea_leaf_crop", Season.WINTER, true);
		test.succeed();
	}

	private static void expectWithered(final GameTestHelper test, final String crop, final Season season) {
		test.setBlock(SOIL, Blocks.FARMLAND);
		test.setBlock(CROP, aged(crop, 0));
		in(test, season, () -> tick(test, CROP));
		test.assertBlockPresent(block("withered_crop"), CROP);
	}

	/** 어린 작물을 심고 그 철을 보내게 한다. 자라지 않더라도 시들지는 않아야 한다. */
	private static void expectGrowth(final GameTestHelper test, final String crop, final Season season, final boolean grows) {
		test.setBlock(CROP, aged(crop, 0));
		in(test, season, () -> tick(test, CROP));
		test.assertBlockPresent(block(crop), CROP);
		expect(test, age(test, CROP) == (grows ? 7 : 0), season + "의 " + crop + " 나이가 " + age(test, CROP));
	}

	@GameTest(skyAccess = true)
	public void rainFollowsTropicalSeasons(final GameTestHelper test) {
		for (var tropical : List.of(Biomes.JUNGLE, Biomes.SAVANNA)) {
			biome(test, tropical);
			expectRain(test, Season.SUMMER, Biome.Precipitation.RAIN);
			expectRain(test, Season.WINTER, Biome.Precipitation.NONE);
		}
		biome(test, Biomes.DESERT);
		expectRain(test, Season.SUMMER, Biome.Precipitation.NONE);
		for (var snowy : List.of(Biomes.TAIGA, Biomes.SWAMP)) {
			biome(test, snowy);
			expectRain(test, Season.AUTUMN, Biome.Precipitation.RAIN);
			expectRain(test, Season.WINTER, Biome.Precipitation.SNOW);
		}
		test.succeed();
	}

	private static void expectRain(final GameTestHelper test, final Season season, final Biome.Precipitation expected) {
		ServerLevel level = test.getLevel();
		float rain = level.getRainLevel(1.0F);
		level.setRainLevel(1.0F);
		try {
			in(test, season, () -> {
				Biome.Precipitation found = level.precipitationAt(test.absolutePos(CROP));
				expect(test, found == expected, season + "에 " + expected + "이어야 하는데 " + found);
			});
		} finally {
			level.setRainLevel(rain);
		}
	}

	@GameTest
	public void cropsWaitForTheirSeason(final GameTestHelper test) {
		farm(test, Biomes.PLAINS);
		test.setBlock(CROP, aged("strawberry_crop", 0));
		in(test, Season.SUMMER, () -> {
			tick(test, CROP);
			use(test, test.makeMockPlayer(GameType.SURVIVAL), Items.BONE_MEAL, CROP);
		});
		expect(test, age(test, CROP) == 0, "딸기는 여름에 멈춰 있어야 하는데 나이가 " + age(test, CROP));
		in(test, Season.SPRING, () -> tick(test, CROP));
		expect(test, age(test, CROP) == 7, "딸기는 봄에 다 자라야 하는데 나이가 " + age(test, CROP));
		in(test, Season.SUMMER, () -> tick(test, CROP));
		expect(test, age(test, CROP) == 7, "여름에는 시들지 않아야 한다");
		test.succeed();
	}

	@GameTest
	public void seedsShowTheirSeason(final GameTestHelper test) {
		expectTooltip(test, "strawberry_seeds", "[temperate]", "season=[spring]");
		expectTooltip(test, "rice", "[wet]", "season=[summer, autumn]");
		expectTooltip(test, "shiitake_spawn", "[temperate]", "season=[spring, autumn]");
		expectTooltip(test, "apple_sapling", "[temperate]", "fruit_season=[autumn]");
		expectTooltip(test, "wasabi", "[wet]", "season=[spring, autumn, winter]");
		expectTooltip(test, "ginger", "[hot]", "season=[rainy]");
		expectTooltip(test, "avocado_sapling", "[hot]", "fruit_season=[rainy, dry]");
		expectTooltip(test, "rice", "[wet]", "tropics=[rainy]");
		expect(test, tooltip(test, item("strawberry_seeds")).stream().noneMatch(line -> line.contains("tropics")), "열대에서 자라지 않는 딸기에는 열대의 제철이 없어야 한다");
		test.succeed();
	}

	/** 심지 않는 수확물과 나무 열매에는 기후 없이 제철만 나온다. */
	@GameTest
	public void produceShowsItsSeason(final GameTestHelper test) {
		Map.of("strawberry", "[spring]", "shiitake", "[spring, autumn]", "avocado", "[rainy, dry]").forEach((name, seasons) -> {
			List<String> shown = tooltip(test, item(name));
			expect(test, shown.equals(List.of("tooltip.shared_soil.season=" + seasons)), name + "의 설명: " + shown);
		});
		test.succeed();
	}

	private static void expectTooltip(final GameTestHelper test, final String name, final String climate, final String season) {
		List<String> shown = tooltip(test, item(name));
		expect(test, shown.containsAll(List.of("tooltip.shared_soil.climate=" + climate, "tooltip.shared_soil." + season)), name + "의 설명: " + shown);
	}

	@GameTest
	public void greenhouseIgnoresSeason(final GameTestHelper test) {
		farm(test, Biomes.PLAINS);
		test.setBlock(ROOF, Blocks.GLASS);
		test.setBlock(ROOF.east(), BountifulCore.GREENHOUSE);
		test.setBlock(CROP, aged("strawberry_crop", 0));
		in(test, Season.WINTER, () -> tick(test, CROP));
		expect(test, test.getBlockState(CROP).is(block("strawberry_crop")) && age(test, CROP) == 7, "온실에서는 겨울에도 자라야 한다");
		test.succeed();
	}

	@GameTest
	public void farmerWaitsForSpringToReplant(final GameTestHelper test) {
		farm(test, Biomes.PLAINS);
		test.setBlock(CROP, block("withered_crop"));
		in(test, Season.WINTER, () -> letFarmerWork(test, CROP, item("strawberry_seeds")));
		test.assertBlockPresent(block("withered_crop"), CROP);
		in(test, Season.SPRING, () -> letFarmerWork(test, CROP, item("strawberry_seeds")));
		test.assertBlockPresent(block("strawberry_crop"), CROP);
		test.succeed();
	}

	@GameTest
	public void fieldCropsWitherInWinter(final GameTestHelper test) {
		farm(test, Biomes.PLAINS);
		test.setBlock(CROP, aged("strawberry_crop", 7));
		in(test, Season.WINTER, () -> tick(test, CROP));
		test.assertBlockPresent(block("withered_crop"), CROP);
		test.assertBlockPresent(Blocks.FARMLAND, SOIL);
		// 시든 작물을 치우지 않고 그 위에 바로 심는다
		use(test, test.makeMockPlayer(GameType.SURVIVAL), item("muskmelon_seeds"), SOIL);
		test.assertBlockPresent(block("muskmelon_crop"), CROP);
		test.succeed();
	}

	@GameTest
	public void witheredWaterCropLeavesWater(final GameTestHelper test) {
		biome(test, Biomes.SWAMP);
		pool(test);
		test.setBlock(CROP, aged("rice_crop", 7));
		in(test, Season.WINTER, () -> tick(test, CROP));
		test.assertBlockPresent(Blocks.WATER, CROP);
		test.succeed();
	}

	@GameTest
	public void witheredVineLeavesTrellis(final GameTestHelper test) {
		farm(test, Biomes.PLAINS);
		test.setBlock(CROP, block("trellis"));
		test.setBlock(CROP.above(), block("trellis"));
		use(test, test.makeMockPlayer(GameType.SURVIVAL), item("grape_seeds"), SOIL);
		in(test, Season.AUTUMN, () -> tick(test, CROP));
		BlockState upper = test.getBlockState(CROP.above());
		expect(test, upper.is(block("grape_crop")) && upper.getValue(TrellisCropBlock.HALF) == DoubleBlockHalf.UPPER, "가을에는 포도가 2칸으로 자라야 한다");
		in(test, Season.WINTER, () -> tick(test, CROP));
		test.assertBlockPresent(block("trellis"), CROP);
		test.assertBlockPresent(block("trellis"), CROP.above());
		test.succeed();
	}

	@GameTest(maxTicks = 20000)
	public void mushroomsOnlyPauseInWinter(final GameTestHelper test) {
		test.setBlock(SOIL, Blocks.OAK_LOG);
		test.setBlock(CROP, mushroom(1));
		for (Direction side : Direction.values()) {
			if (side != Direction.DOWN) {
				test.setBlock(CROP.relative(side), Blocks.STONE);
			}
		}
		whenDark(test, 10000, () -> {
			biome(test, Biomes.PLAINS);
			in(test, Season.WINTER, () -> tick(test, CROP));
			expect(test, test.getBlockState(CROP) == mushroom(1), "버섯은 겨울에 시들지 않고 멈춰 있어야 한다");
			in(test, Season.SPRING, () -> tick(test, CROP));
			expect(test, test.getBlockState(CROP) == mushroom(MushroomCropBlock.MAX_AGE), "제철이 오면 다시 자라야 한다");
			in(test, Season.WINTER, () -> tick(test, CROP));
			expect(test, test.getBlockState(CROP) == mushroom(MushroomCropBlock.MAX_AGE), "다 자란 버섯도 겨울에 남아야 한다");
			test.succeed();
		});
	}

	/** 버섯이 자랄 만큼 어두워진 다음에 한다. 막 만든 땅에서는 벽을 놓아도 빛이 그대로 남을 때가 있어서, 벽을 다시 놓아 새로 계산하게 한다. */
	private static void whenDark(final GameTestHelper test, final int left, final Runnable next) {
		test.runAfterDelay(1, () -> {
			if (Growing.isDarkEnough(test.getLevel(), test.absolutePos(CROP))) {
				next.run();
			} else {
				expect(test, left > 0, "버섯 자리가 어두워지지 않는다");
				if (left % 20 == 0) {
					test.setBlock(CROP.above(), Blocks.GLASS);
					test.setBlock(CROP.above(), Blocks.STONE);
				}
				whenDark(test, left - 1, next);
			}
		});
	}

	private static BlockState mushroom(final int age) {
		return block("shiitake_crop").defaultBlockState().setValue(MushroomCropBlock.AGE, age);
	}

	@GameTest
	public void treesSurviveWinter(final GameTestHelper test) {
		biome(test, Biomes.PLAINS);
		BlockPos leaf = new BlockPos(4, 4, 4);
		fruitLeaves(test, leaf, "apple", Blocks.OAK_LOG);
		in(test, Season.SUMMER, () -> bearFruit(test, leaf));
		test.assertBlockPresent(Blocks.AIR, leaf.below());
		in(test, Season.AUTUMN, () -> bearFruit(test, leaf));
		expect(test, isRipe(test, leaf), "사과는 가을에 익어야 한다");
		in(test, Season.WINTER, () -> bearFruit(test, leaf));
		expect(test, isRipe(test, leaf), "익은 사과는 겨울에도 남아야 한다");

		test.setBlock(leaf.west(), Blocks.AIR);
		test.setBlock(leaf, Blocks.AIR);
		test.setBlock(SOIL, Blocks.DIRT);
		test.setBlock(CROP, block("apple_sapling"));
		in(test, Season.WINTER, () -> tick(test, CROP));
		test.assertBlockPresent(block("apple_sapling"), CROP);
		in(test, Season.SPRING, () -> tick(test, CROP));
		test.assertBlockPresent(Blocks.OAK_LOG, CROP);
		test.succeed();
	}

	@GameTest
	public void vanillaCropsFollowSeasonsOnlyWhenEnabled(final GameTestHelper test) {
		farm(test, Biomes.PLAINS);
		test.setBlock(CROP, Blocks.WHEAT);
		in(test, Season.WINTER, () -> tick(test, CROP));
		expect(test, test.getBlockState(CROP).is(Blocks.WHEAT) && age(test, CROP) == 7, "규칙이 꺼져 있으면 겨울에도 밀이 자라야 한다");

		ServerLevel level = test.getLevel();
		level.getGameRules().set(VanillaCrops.ENABLED, true, level.getServer());
		try {
			in(test, Season.WINTER, () -> tick(test, CROP));
			test.assertBlockPresent(block("withered_crop"), CROP);
			test.setBlock(CROP, Blocks.CARROTS);
			in(test, Season.SUMMER, () -> tick(test, CROP));
			expect(test, age(test, CROP) == 0, "당근은 여름에 멈춰 있어야 한다");
			test.setBlock(CROP, Blocks.POTATOES);
			in(test, Season.AUTUMN, () -> tick(test, CROP));
			expect(test, age(test, CROP) == 0, "감자는 가을에 멈춰 있어야 한다");
			in(test, Season.SUMMER, () -> tick(test, CROP));
			expect(test, age(test, CROP) == 7, "감자는 여름에 자라야 한다");
			test.setBlock(CROP, Blocks.BEETROOTS);
			in(test, Season.WINTER, () -> tick(test, CROP));
			test.assertBlockPresent(Blocks.BEETROOTS, CROP);
			expect(test, test.getBlockState(CROP) != Blocks.BEETROOTS.defaultBlockState(), "비트는 겨울에도 자라야 한다");
			biome(test, Biomes.TAIGA);
			test.setBlock(SOIL, Blocks.GRASS_BLOCK);
			test.setBlock(CROP, Blocks.SWEET_BERRY_BUSH);
			in(test, Season.WINTER, () -> tick(test, CROP));
			expect(test, test.getBlockState(CROP) == Blocks.SWEET_BERRY_BUSH.defaultBlockState(), "달콤한 열매 덤불은 겨울에 멈추기만 해야 한다");
		} finally {
			level.getGameRules().set(VanillaCrops.ENABLED, false, level.getServer());
		}
		test.succeed();
	}

	@GameTest(skyAccess = true)
	public void winterCoverMeltsButPlacedSnowStays(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		BlockPos ground = SOIL.east(2);
		BlockPos placed = SOIL.west(2);
		pool(test);
		test.setBlock(CROP, Blocks.WATER);
		test.setBlock(ground, Blocks.STONE);
		test.setBlock(placed, Blocks.STONE);
		test.setBlock(placed.above(), Blocks.SNOW);
		float rain = level.getRainLevel(1.0F);
		level.setRainLevel(1.0F);
		try {
			for (var untouched : List.of(Biomes.JUNGLE, Biomes.DESERT, Biomes.LUSH_CAVES)) {
				biome(test, untouched);
				in(test, Season.WINTER, () -> weather(test, 1, CROP, ground));
				test.assertBlockPresent(Blocks.WATER, CROP);
				test.assertBlockPresent(Blocks.AIR, ground.above());
			}

			for (var snowy : List.of(Biomes.TAIGA, Biomes.SWAMP)) {
				biome(test, snowy);
				in(test, Season.WINTER, () -> weather(test, 1, CROP, ground));
				test.assertBlockPresent(Blocks.ICE, CROP);
				test.assertBlockPresent(Blocks.SNOW, ground.above());
				in(test, Season.SPRING, () -> weather(test, 600, CROP, ground));
				test.assertBlockPresent(Blocks.WATER, CROP);
				test.assertBlockPresent(Blocks.AIR, ground.above());
			}

			biome(test, Biomes.PLAINS);
			in(test, Season.AUTUMN, () -> {
				weather(test, 1, CROP, ground);
				expect(test, level.precipitationAt(test.absolutePos(ground.above())) == Biome.Precipitation.RAIN, "가을 평원에는 비가 와야 한다");
			});
			test.assertBlockPresent(Blocks.WATER, CROP);
			test.assertBlockPresent(Blocks.AIR, ground.above());

			in(test, Season.WINTER, () -> {
				weather(test, 1, CROP, ground, placed);
				expect(test, level.precipitationAt(test.absolutePos(ground.above())) == Biome.Precipitation.SNOW, "겨울 평원에는 눈이 와야 한다");
			});
			test.assertBlockPresent(Blocks.ICE, CROP);
			test.assertBlockPresent(Blocks.SNOW, ground.above());
			String saved = SerializableChunkData.copyOf(level, level.getChunkAt(test.absolutePos(CROP))).write().toString();
			expect(test, saved.contains("farming_season:winter_cover"), "녹일 자리가 월드에 저장되어야 한다");

			level.setRainLevel(0.0F);
			in(test, Season.SPRING, () -> weather(test, 600, CROP, ground, placed));
			test.assertBlockPresent(Blocks.WATER, CROP);
			test.assertBlockPresent(Blocks.AIR, ground.above());
			test.assertBlockPresent(Blocks.SNOW, placed.above());
		} finally {
			level.setRainLevel(rain);
		}
		test.succeed();
	}

	/** 겨울에 언 얼음과 쌓인 눈을 치우고 그 자리에 사람이 새로 놓은 것은 봄에도 남아야 한다. */
	@GameTest(skyAccess = true)
	public void playerIceAndSnowStayWhereWinterCoverWas(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		BlockPos ground = SOIL.east(2);
		BlockPos raised = SOIL.west(2);
		biome(test, Biomes.PLAINS);
		pool(test);
		test.setBlock(CROP, Blocks.WATER);
		test.setBlock(ground, Blocks.STONE);
		test.setBlock(raised, Blocks.STONE);
		float rain = level.getRainLevel(1.0F);
		level.setRainLevel(1.0F);
		try {
			in(test, Season.WINTER, () -> weather(test, 1, CROP, ground, raised));
			test.assertBlockPresent(Blocks.ICE, CROP);
			test.assertBlockPresent(Blocks.SNOW, ground.above());
			test.assertBlockPresent(Blocks.SNOW, raised.above());
			for (BlockPos pos : List.of(CROP, ground.above())) {
				BlockState cover = test.getBlockState(pos);
				test.setBlock(pos, Blocks.AIR);
				test.setBlock(pos, cover);
			}
			test.setBlock(raised.above(), Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 4));
			level.setRainLevel(0.0F);
			in(test, Season.SPRING, () -> weather(test, 600, CROP, ground, raised));
			test.assertBlockPresent(Blocks.ICE, CROP);
			test.assertBlockPresent(Blocks.SNOW, ground.above());
			test.assertBlockPresent(Blocks.SNOW, raised.above());
		} finally {
			level.setRainLevel(rain);
		}
		test.succeed();
	}

	/** 게임이 눈과 얼음을 만들 때 부르는 함수를 그 칸에 직접 부른다. */
	private static void weather(final GameTestHelper test, final int times, final BlockPos... columns) {
		for (int i = 0; i < times; i++) {
			for (BlockPos column : columns) {
				test.getLevel().tickPrecipitation(test.absolutePos(column));
			}
		}
	}

	private static void pool(final GameTestHelper test) {
		test.setBlock(SOIL, Blocks.DIRT);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			test.setBlock(CROP.relative(side), Blocks.DIRT);
		}
	}

	private static void expectDate(final GameTestHelper test, final long days, final Season season, final int day) {
		setTime(test.getLevel(), days * DAY);
		SeasonClock now = SeasonClock.of(test.getLevel());
		expect(test, now.season() == season && now.day() == day, days + "일이 지나면 " + season + " " + day + "일이어야 하는데 " + now);
	}

	private static void in(final GameTestHelper test, final Season season, final Runnable action) {
		ServerLevel level = test.getLevel();
		long before = level.getOverworldClockTime();
		setTime(level, season.ordinal() * 10 * DAY + 6000);
		try {
			action.run();
		} finally {
			setTime(level, before);
		}
	}

	private static void setTime(final ServerLevel level, final long ticks) {
		level.getServer().clockManager().setTotalTicks(level.registryAccess().getOrThrow(WorldClocks.OVERWORLD), ticks);
	}
}
