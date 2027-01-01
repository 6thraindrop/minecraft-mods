package bountifulcrops.test;

import bountifulcrops.core.BountifulCore;
import bountifulcrops.core.FieldCropBlock;
import bountifulcrops.core.Growing;
import bountifulcrops.core.TrellisCropBlock;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.feature.Feature;

/** 딸기, 멜론, 포도, 사과나무로 과일 모드의 규칙을 확인한다. */
public class FruitRulesTest extends RuleTest {
	// ---- 딸기: 기후, 온실, 수확 ----

	@GameTest
	public void strawberryGrowsInMatchingBiome(final GameTestHelper test) {
		plantStrawberry(test, Biomes.PLAINS, 0);
		tick(test, CROP);
		expect(test, age(test, CROP) == 7, "평원에서 딸기가 다 자라야 하는데 나이가 " + age(test, CROP));
		test.succeed();
	}

	@GameTest
	public void strawberryWithersInWrongBiome(final GameTestHelper test) {
		plantStrawberry(test, Biomes.DESERT, 2);
		tick(test, CROP);
		test.assertBlockPresent(block("withered_crop"), CROP);
		test.assertBlockPresent(Blocks.FARMLAND, SOIL);
		test.succeed();
	}

	@GameTest
	public void greenhouseIgnoresBiome(final GameTestHelper test) {
		plantStrawberry(test, Biomes.DESERT, 0);
		test.setBlock(ROOF, Blocks.GLASS);
		test.setBlock(ROOF.offset(4, 0, 4), BountifulCore.GREENHOUSE);
		tick(test, CROP);
		expect(test, age(test, CROP) == 7, "온실에서는 사막에서도 자라야 하는데 나이가 " + age(test, CROP));
		test.succeed();
	}

	@GameTest
	public void solidBlockUnderGlassIsNotGreenhouse(final GameTestHelper test) {
		plantStrawberry(test, Biomes.DESERT, 0);
		test.setBlock(ROOF, Blocks.GLASS);
		test.setBlock(ROOF.east(), BountifulCore.GREENHOUSE);
		test.setBlock(ROOF.below(), Blocks.STONE_SLAB);
		tick(test, CROP);
		test.assertBlockPresent(block("withered_crop"), CROP);
		test.succeed();
	}

	@GameTest
	public void glassWithoutGreenhouseBlockIsNotGreenhouse(final GameTestHelper test) {
		plantStrawberry(test, Biomes.DESERT, 0);
		test.setBlock(ROOF, Blocks.GLASS);
		tick(test, CROP);
		test.assertBlockPresent(block("withered_crop"), CROP);
		test.succeed();
	}

	@GameTest
	public void greenhouseBlockReachesFourBlocksAndTwoUpOrDown(final GameTestHelper test) {
		test.setBlock(ROOF, Blocks.GLASS);
		for (int x = 0; x <= 5; x++) {
			for (int z = 0; z <= 5; z++) {
				if (x + z > 0) {
					expectGreenhouse(test, ROOF.offset(x, 0, z), x <= 4 && z <= 4);
				}
			}
		}
		for (int y = -3; y <= 3; y++) {
			expectGreenhouse(test, ROOF.offset(4, y, 4), Math.abs(y) <= 2);
			expectGreenhouse(test, ROOF.offset(5, y, 0), false);
		}
		// 온실 블록 바로 아래도 온실이다
		expectGreenhouse(test, ROOF, true);
		test.succeed();
	}

	private static void expectGreenhouse(final GameTestHelper test, final BlockPos greenhouse, final boolean expected) {
		BlockState before = test.getBlockState(greenhouse);
		test.setBlock(greenhouse, BountifulCore.GREENHOUSE);
		boolean found = Growing.isInGreenhouse(test.getLevel(), test.absolutePos(CROP));
		test.setBlock(greenhouse, before);
		expect(test, found == expected, "온실 블록이 유리에서 " + greenhouse.subtract(ROOF).toShortString() + " 떨어져 있을 때 온실 판정이 " + found);
	}

	@GameTest
	public void onlyBlocksCoveringTheirSpaceHideGreenhouseRoof(final GameTestHelper test) {
		test.setBlock(ROOF, BountifulCore.GREENHOUSE);
		for (String name : List.of("torch", "lantern", "iron_chain", "white_carpet", "oak_trapdoor", "oak_fence", "cobblestone_wall", "glass_pane", "chest", "ladder", "snow")) {
			expectRoofSeenThrough(test, name, true);
		}
		for (String name : List.of("stone", "stone_slab", "oak_stairs", "farmland", "dirt_path", "ice")) {
			expectRoofSeenThrough(test, name, false);
		}
		test.succeed();
	}

	private static void expectRoofSeenThrough(final GameTestHelper test, final String name, final boolean expected) {
		test.setBlock(ROOF.below(), BuiltInRegistries.BLOCK.getOptional(Identifier.withDefaultNamespace(name)).orElseThrow());
		boolean found = Growing.isInGreenhouse(test.getLevel(), test.absolutePos(CROP));
		expect(test, found == expected, "지붕 아래에 " + name + " 블록이 있을 때 온실 판정이 " + found);
	}

	@GameTest
	public void farmerPlantsOnlySeedsThatSurvive(final GameTestHelper test) {
		farm(test, Biomes.DESERT);
		test.setBlock(CROP, block("withered_crop"));
		letFarmerWork(test, CROP, item("strawberry_seeds"));
		test.assertBlockPresent(block("withered_crop"), CROP);
		farm(test, Biomes.PLAINS);
		letFarmerWork(test, CROP, item("strawberry_seeds"));
		test.assertBlockPresent(block("strawberry_crop"), CROP);
		test.setBlock(CROP, Blocks.AIR);
		letFarmerWork(test, CROP, item("strawberry_seeds"));
		test.assertBlockPresent(block("strawberry_crop"), CROP);
		test.setBlock(CROP, Blocks.AIR);
		letFarmerWork(test, CROP, Items.WHEAT_SEEDS);
		test.assertBlockPresent(Blocks.WHEAT, CROP);
		test.succeed();
	}

	@GameTest(maxTicks = 100)
	public void waterHarvestsFieldCrop(final GameTestHelper test) {
		plantStrawberry(test, Biomes.PLAINS, 7);
		pourOnto(test);
		test.succeedWhen(() -> {
			test.assertBlockPresent(Blocks.WATER, CROP);
			expect(test, drops(test, item("strawberry")) >= 2, "물에 쓸린 딸기가 떨어져야 한다: " + drops(test, item("strawberry")));
		});
	}

	@GameTest(maxTicks = 100)
	public void waterHarvestsTrellisCropOnce(final GameTestHelper test) {
		farm(test, Biomes.PLAINS);
		test.setBlock(CROP, aged("grape_crop", 7));
		test.setBlock(CROP.above(), aged("grape_crop", 7).setValue(TrellisCropBlock.HALF, DoubleBlockHalf.UPPER));
		pourOnto(test);
		test.succeedWhen(() -> {
			test.assertBlockPresent(Blocks.WATER, CROP);
			test.assertBlockPresent(Blocks.AIR, CROP.above());
			int grapes = drops(test, item("grape"));
			int trellises = drops(test, item("trellis"));
			expect(test, grapes >= 2 && grapes <= 4 && trellises == 2, "포도 2~4개와 지지대 2개가 떨어져야 한다: " + grapes + ", " + trellises);
		});
	}

	@GameTest
	public void helperBlocksAreCrafted(final GameTestHelper test) {
		Item stick = Items.STICK;
		Item none = Items.AIR;
		ItemStack trellis = craft(test, stick, none, stick, none, none, none, stick, none, stick);
		expect(test, trellis.is(item("trellis")) && trellis.getCount() == 2, "네 모서리의 막대기로 지지대 2개가 나와야 하는데 " + trellis);
		expect(test, craft(test, stick, none, stick, none, stick, none, stick, none, stick).isEmpty(), "막대기 5개로는 만들 수 없어야 한다");
		ItemStack greenhouse = craft(test, Items.MAGMA_CREAM, Items.PACKED_ICE, Items.GLASS);
		expect(test, greenhouse.is(item("greenhouse")) && greenhouse.getCount() == 2, "마그마 크림, 꽁꽁 언 얼음, 유리로 온실 블록 2개가 나와야 하는데 " + greenhouse);
		test.succeed();
	}

	@GameTest
	public void onlyGlassBlocksMakeGreenhouseRoof(final GameTestHelper test) {
		test.setBlock(ROOF.east(), BountifulCore.GREENHOUSE);
		Map.of(
			"glass", true, "tinted_glass", true, "red_stained_glass", true, "glass_pane", false, "red_stained_glass_pane", false, "ice", false
		).forEach((name, expected) -> {
			test.setBlock(ROOF, BuiltInRegistries.BLOCK.getOptional(Identifier.withDefaultNamespace(name)).orElseThrow());
			boolean found = Growing.isInGreenhouse(test.getLevel(), test.absolutePos(CROP));
			expect(test, found == expected, name + " 지붕의 온실 판정이 " + found);
		});
		test.succeed();
	}

	@GameTest
	public void boneMealFollowsClimate(final GameTestHelper test) {
		plantStrawberry(test, Biomes.DESERT, 0);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		use(test, player, Items.BONE_MEAL, CROP);
		expect(test, age(test, CROP) == 0, "사막에서는 뼛가루가 듣지 않아야 한다");
		biome(test, Biomes.PLAINS);
		use(test, player, Items.BONE_MEAL, CROP);
		expect(test, age(test, CROP) > 0, "평원에서는 뼛가루가 들어야 한다");
		test.succeed();
	}

	@GameTest
	public void strawberryRegrowsAfterHarvest(final GameTestHelper test) {
		plantStrawberry(test, Biomes.PLAINS, 6);
		test.useBlock(CROP);
		expect(test, age(test, CROP) == 6 && drops(test, item("strawberry")) == 0, "덜 자란 딸기는 수확되지 않아야 한다");
		test.setBlock(CROP, aged("strawberry_crop", 7));
		test.useBlock(CROP);
		int dropped = drops(test, item("strawberry"));
		expect(test, dropped >= 2 && dropped <= 4, "딸기가 2~4개 나와야 하는데 " + dropped + "개");
		expect(test, age(test, CROP) == FieldCropBlock.AGE_AFTER_HARVEST, "수확 뒤 다시 자라는 상태여야 한다");
		tick(test, CROP);
		expect(test, age(test, CROP) == 7, "수확한 딸기가 다시 열려야 한다");
		test.succeed();
	}

	@GameTest
	public void melonIsHarvestedOnce(final GameTestHelper test) {
		farm(test, Biomes.DESERT);
		test.setBlock(CROP, aged("muskmelon_crop", 7));
		test.useBlock(CROP);
		test.assertBlockPresent(Blocks.AIR, CROP);
		test.assertBlockPresent(Blocks.FARMLAND, SOIL);
		int melons = drops(test, item("muskmelon"));
		expect(test, melons >= 3 && melons <= 6, "느린 작물인 멜론은 3~6개 나와야 하는데 " + melons + "개");
		int seeds = drops(test, item("muskmelon_seeds"));
		expect(test, seeds >= 2 && seeds <= 4, "멜론 씨앗은 2~4개 나와야 하는데 " + seeds + "개");
		test.succeed();
	}

	@GameTest
	public void dryFarmlandStaysUnderCrops(final GameTestHelper test) {
		for (BlockState crop : new BlockState[] {aged("strawberry_crop", 0), aged("grape_crop", 0), block("trellis").defaultBlockState(), block("withered_crop").defaultBlockState()}) {
			test.setBlock(SOIL, Blocks.FARMLAND);
			test.setBlock(CROP, crop);
			tick(test, SOIL);
			test.assertBlockPresent(Blocks.FARMLAND, SOIL);
		}
		test.setBlock(CROP, Blocks.AIR);
		tick(test, SOIL);
		test.assertBlockPresent(Blocks.DIRT, SOIL);
		test.succeed();
	}

	// ---- 포도: 지지대 ----

	@GameTest
	public void grapeNeedsTrellis(final GameTestHelper test) {
		farm(test, Biomes.PLAINS);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		use(test, player, item("grape_seeds"), SOIL);
		expect(test, test.getBlockState(CROP).isAir(), "지지대가 없으면 포도를 심을 수 없어야 한다");
		use(test, player, BountifulCore.TRELLIS_ITEM, SOIL);
		test.assertBlockPresent(BountifulCore.TRELLIS, CROP);
		use(test, player, item("grape_seeds"), CROP);
		test.assertBlockPresent(block("grape_crop"), CROP);
		test.succeed();
	}

	@GameTest
	public void grapeClimbsSecondTrellis(final GameTestHelper test) {
		farm(test, Biomes.PLAINS);
		test.setBlock(CROP, aged("grape_crop", 0));
		tick(test, CROP);
		expect(test, age(test, CROP) == TrellisCropBlock.MAX_AGE_ALONE, "지지대가 1칸이면 중간까지만 자라야 하는데 나이가 " + age(test, CROP));

		test.setBlock(CROP.above(), BountifulCore.TRELLIS);
		tick(test, CROP);
		expect(test, age(test, CROP) == 7 && age(test, CROP.above()) == 7, "지지대가 2칸이면 두 칸 모두 다 자라야 한다");
		expect(test, test.getBlockState(CROP.above()).getValue(TrellisCropBlock.HALF) == DoubleBlockHalf.UPPER, "위 칸은 덩굴 윗부분이어야 한다");

		test.useBlock(CROP.above());
		expect(test, drops(test, item("grape")) >= 2, "윗부분을 눌러도 포도가 나와야 한다");
		expect(test, age(test, CROP) == 4 && age(test, CROP.above()) == 4, "수확하면 두 칸이 함께 되돌아가야 한다");
		test.succeed();
	}

	@GameTest
	public void brokenGrapeReturnsTrellises(final GameTestHelper test) {
		farm(test, Biomes.PLAINS);
		test.setBlock(CROP, aged("grape_crop", 3));
		test.setBlock(CROP.above(), BountifulCore.TRELLIS);
		tick(test, CROP);
		test.getLevel().destroyBlock(test.absolutePos(CROP), true);
		test.runAfterDelay(2, () -> {
			test.assertBlockPresent(Blocks.AIR, CROP);
			test.assertBlockPresent(Blocks.AIR, CROP.above());
			expect(test, drops(test, BountifulCore.TRELLIS_ITEM) == 2, "지지대 2개가 돌아와야 하는데 " + drops(test, BountifulCore.TRELLIS_ITEM) + "개");
			expect(test, drops(test, item("grape_seeds")) == 1, "씨앗은 1개만 나와야 하는데 " + drops(test, item("grape_seeds")) + "개");
			test.succeed();
		});
	}

	/** 익은 덩굴은 어느 칸을 부숴도 열매가 한 번 분량(2~4개)만 나와야 한다. */
	@GameTest
	public void brokenRipeGrapeDropsFruitOnce(final GameTestHelper test) {
		farm(test, Biomes.PLAINS);
		for (BlockPos broken : List.of(CROP.above(), CROP)) {
			test.killAllEntities();
			test.setBlock(CROP, aged("grape_crop", 3));
			test.setBlock(CROP.above(), BountifulCore.TRELLIS);
			tick(test, CROP);
			expect(test, age(test, CROP.above()) == 7, "포도가 두 칸 모두 익어야 한다");
			test.getLevel().destroyBlock(test.absolutePos(broken), true);
			int grapes = drops(test, item("grape"));
			expect(test, grapes >= 2 && grapes <= 4, (broken.equals(CROP) ? "아래" : "위") + " 칸을 부수면 포도가 2~4개 나와야 하는데 " + grapes + "개");
			if (!broken.equals(CROP)) {
				expect(test, age(test, CROP) == TrellisCropBlock.MAX_AGE_ALONE, "위 칸을 부수면 아래 칸은 남아 덜 자란 덩굴이 되어야 한다");
			}
			test.setBlock(CROP, Blocks.AIR);
		}
		test.succeed();
	}

	// ---- 사과나무 ----

	/** 묘목은 밝아야 자라는데 시험 월드는 이어 쓰여 밤일 수 있으므로, 낮으로 바꾸고 밝아질 때까지 잠깐 기다린다. */
	@GameTest(environment = "bountiful_tests:day", maxTicks = 20000)
	public void appleSaplingFollowsClimate(final GameTestHelper test) {
		test.setBlock(SOIL, Blocks.GRASS_BLOCK);
		test.setBlock(CROP, block("apple_sapling"));
		// 시험 환경이 맞춘 시각은 땅을 불러오는 동안 밤까지 지나갈 수 있어서, 시작할 때 다시 맞춘다
		test.setTime(6000);
		test.startSequence().thenWaitUntil(() -> expect(test, test.getLevel().getMaxLocalRawBrightness(test.absolutePos(CROP.above())) >= 9, "아직 밝아지지 않았다")).thenExecute(() -> growAppleTree(test)).thenSucceed();
	}

	private static void growAppleTree(final GameTestHelper test) {
		biome(test, Biomes.DESERT);
		tick(test, CROP);
		test.assertBlockPresent(block("apple_sapling"), CROP);
		biome(test, Biomes.PLAINS);
		tick(test, CROP);
		test.assertBlockPresent(Blocks.OAK_LOG, CROP);
		int leaves = 0;
		for (BlockPos pos : BlockPos.betweenClosed(CROP.offset(-3, 0, -3), CROP.offset(3, 8, 3))) {
			BlockState state = test.getBlockState(pos);
			expect(test, !state.is(Blocks.OAK_LEAVES), "바닐라 참나무 잎이 섞이면 안 된다");
			leaves += state.is(block("apple_leaves")) || state.is(block("apple_fruit_leaves")) ? 1 : 0;
		}
		expect(test, leaves > 20, "사과나무 잎이 달려야 하는데 " + leaves + "개");
	}

	private static final BlockPos LEAF = new BlockPos(3, 4, 3);

	@GameTest
	public void appleRipensAndRegrows(final GameTestHelper test) {
		biome(test, Biomes.DESERT);
		fruitLeaves(test, LEAF, "apple", Blocks.OAK_LOG);
		bearFruit(test, LEAF);
		test.assertBlockPresent(Blocks.AIR, LEAF.below());
		biome(test, Biomes.PLAINS);
		tick(test, LEAF);
		expect(test, test.getBlockState(LEAF.below()).equals(block("apple_fruit").defaultBlockState()), "잎 아래에 사과꽃이 먼저 피어야 한다");
		test.useBlock(LEAF.below());
		expect(test, drops(test, Items.APPLE) == 0, "덜 익은 것은 딸 수 없어야 한다");
		tick(test, LEAF.below());
		expect(test, isRipe(test, LEAF), "평원에서는 사과가 익어야 한다");
		test.useBlock(LEAF.below());
		expect(test, drops(test, Items.APPLE) >= 1 && test.getBlockState(LEAF.below()).isAir(), "사과를 따면 잎은 남고 열매만 없어져야 한다");
		bearFruit(test, LEAF);
		expect(test, isRipe(test, LEAF), "딴 자리에 사과가 다시 열려야 한다");
		test.succeed();
	}

	@GameTest
	public void onlyFruitingLeavesNearMatchingLogBear(final GameTestHelper test) {
		biome(test, Biomes.PLAINS);
		// 사람이 놓은 잎도 알맞은 원목에 이어져 있으면 열매를 맺는다
		BlockState placed = block("apple_fruit_leaves").defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
		test.setBlock(LEAF, placed);
		bearFruit(test, LEAF);
		test.assertBlockPresent(Blocks.AIR, LEAF.below());
		test.setBlock(LEAF.west(), Blocks.BIRCH_LOG);
		bearFruit(test, LEAF);
		test.assertBlockPresent(Blocks.AIR, LEAF.below());
		test.setBlock(LEAF.west(), Blocks.STRIPPED_OAK_LOG);
		bearFruit(test, LEAF);
		expect(test, isRipe(test, LEAF), "참나무 원목에 붙은 잎에는 사과가 열려야 한다");
		test.setBlock(LEAF, block("apple_leaves").defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
		bearFruit(test, LEAF);
		test.assertBlockPresent(Blocks.AIR, LEAF.below());

		// 다른 잎을 거쳐도 되지만 원목에서 다섯 칸까지다
		BlockPos log = new BlockPos(0, 5, 6);
		test.setBlock(log, Blocks.OAK_LOG);
		for (int i = 1; i < 7; i++) {
			test.setBlock(log.east(i), i < 5 ? Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true) : placed);
		}
		bearFruit(test, log.east(5));
		bearFruit(test, log.east(6));
		expect(test, isRipe(test, log.east(5)), "원목에서 다섯 칸 떨어진 잎에는 열매가 열려야 한다");
		test.assertBlockPresent(Blocks.AIR, log.east(6).below());
		test.succeed();
	}

	@GameTest
	public void hangingFruitFallsWithItsLeaf(final GameTestHelper test) {
		biome(test, Biomes.PLAINS);
		fruitLeaves(test, LEAF, "apple", Blocks.OAK_LOG);
		bearFruit(test, LEAF);
		test.setBlock(LEAF, Blocks.AIR);
		test.assertBlockPresent(Blocks.AIR, LEAF.below());
		int apples = drops(test, Items.APPLE);
		expect(test, apples >= 1 && apples <= 2, "잎이 없어지면 사과가 1~2개 떨어져야 한다: " + apples);
		test.succeed();
	}

	@GameTest(maxTicks = 100)
	public void waterKnocksFruitOff(final GameTestHelper test) {
		biome(test, Biomes.PLAINS);
		BlockPos leaf = new BlockPos(4, 3, 3);
		for (BlockPos pos : BlockPos.betweenClosed(2, 1, 2, 6, 1, 4)) {
			test.setBlock(pos, Blocks.STONE);
		}
		fruitLeaves(test, leaf, "apple", Blocks.OAK_LOG);
		bearFruit(test, leaf);
		expect(test, isRipe(test, leaf), "사과가 익어야 한다");
		// 물은 가장 가까운 낭떠러지로만 흐르므로, 열매 쪽으로만 흐르게 막는다
		BlockPos spring = leaf.below().east();
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (side != Direction.WEST) {
				test.setBlock(spring.relative(side), Blocks.STONE);
			}
		}
		test.setBlock(spring, Blocks.WATER);
		test.succeedWhen(() -> {
			test.assertBlockPresent(Blocks.WATER, leaf.below());
			test.assertBlockPresent(block("apple_fruit_leaves"), leaf);
			int apples = drops(test, Items.APPLE);
			expect(test, apples >= 1 && apples <= 2, "물이 흘러 들면 사과가 1~2개 떨어져야 한다: " + apples);
		});
	}

	@GameTest
	public void appleLeavesDropAppleSapling(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		int saplings = 0;
		for (int i = 0; i < 2000; i++) {
			for (ItemStack stack : Block.getDrops(block(i % 2 == 0 ? "apple_leaves" : "apple_fruit_leaves").defaultBlockState(), level, test.absolutePos(CROP), null, null, ItemStack.EMPTY)) {
				expect(test, !stack.is(Items.OAK_SAPLING), "참나무 묘목이 나오면 안 된다");
				saplings += stack.is(item("apple_sapling")) ? 1 : 0;
			}
		}
		expect(test, saplings > 40 && saplings < 200, "묘목이 약 5% 나와야 하는데 2000번에 " + saplings + "개");
		test.succeed();
	}

	// ---- 씨앗 구하기 ----

	@GameTest
	public void wildCropsBelongToMatchingBiomes(final GameTestHelper test) {
		for (String crop : List.of("strawberry", "grape", "apple")) {
			expect(test, hasWild(test, Biomes.PLAINS, fruits("wild_" + crop)), "평원에 야생 " + crop + "이 있어야 한다");
			expect(test, !hasWild(test, Biomes.DESERT, fruits("wild_" + crop)), "사막에는 야생 " + crop + "이 없어야 한다");
		}
		test.setBlock(SOIL, Blocks.GRASS_BLOCK);
		Feature wild = test.getLevel().registryAccess().lookupOrThrow(Registries.FEATURE).getValueOrThrow(ResourceKey.create(Registries.FEATURE, fruits("wild_strawberry")));
		wild.place(test.getLevel(), test.getLevel().getChunkSource().getGenerator(), test.getLevel().getRandom(), test.absolutePos(CROP));
		test.assertBlockPresent(block("wild_strawberry"), CROP);
		boolean dropsSeeds = Block.getDrops(test.getBlockState(CROP), test.getLevel(), test.absolutePos(CROP), null, null, ItemStack.EMPTY)
			.stream()
			.anyMatch(stack -> stack.is(item("strawberry_seeds")));
		expect(test, dropsSeeds, "야생 딸기를 캐면 씨앗이 나와야 한다");
		test.succeed();
	}

	@GameTest
	public void grassDropsSeedsOfItsBiome(final GameTestHelper test) {
		biome(test, Biomes.PLAINS);
		int inPlains = grassSeeds(test, ANY_CROP);
		biome(test, Biomes.DESERT);
		int inDesert = grassSeeds(test, "orchardist:strawberry_seeds");
		expect(test, inPlains > 45 && inPlains < 150, "평원의 풀에서 씨앗이 약 3% 나와야 하는데 3000번에 " + inPlains + "개");
		expect(test, inDesert == 0, "사막의 풀에서는 딸기 씨앗이 나오면 안 되는데 " + inDesert + "개");
		expect(test, grassSeeds(test, ANY_CROP, Items.SHEARS) == 0, "가위로 캔 풀에서는 씨앗이 나오지 않아야 한다");
		test.succeed();
	}

	@GameTest
	public void tallGrassDropsSeedsOnce(final GameTestHelper test) {
		biome(test, Biomes.PLAINS);
		BlockState lower = Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER);
		BlockState upper = lower.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER);
		test.setBlock(SOIL, Blocks.GRASS_BLOCK);
		test.getLevel().setBlock(test.absolutePos(CROP), lower, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		test.getLevel().setBlock(test.absolutePos(CROP.above()), upper, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		int fromLower = grassSeeds(test, lower, CROP, ANY_CROP, Items.AIR);
		int fromUpper = grassSeeds(test, upper, CROP.above(), ANY_CROP, Items.AIR);
		expect(test, fromLower > 45 && fromLower < 150, "키 큰 풀의 아래 칸에서 씨앗이 약 3% 나와야 하는데 3000번에 " + fromLower + "개");
		expect(test, fromUpper > 45 && fromUpper < 150, "키 큰 풀의 위 칸에서 씨앗이 약 3% 나와야 하는데 3000번에 " + fromUpper + "개");
		expect(test, grassSeeds(test, lower, CROP, ANY_CROP, Items.SHEARS) == 0, "가위로 캔 키 큰 풀에서는 씨앗이 나오지 않아야 한다");
		test.getLevel().setBlock(test.absolutePos(CROP), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		expect(test, grassSeeds(test, upper, CROP.above(), ANY_CROP, Items.AIR) == 0, "따라서 부서지는 나머지 칸에서는 씨앗이 또 나오면 안 된다");
		test.succeed();
	}

	@GameTest
	public void sweetBerriesGiveWayToModBerries(final GameTestHelper test) {
		for (var biome : List.of(Biomes.TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.SNOWY_TAIGA)) {
			String patch = biome == Biomes.SNOWY_TAIGA ? "patch_rare" : "patch_common";
			for (String vanilla : List.of("patch_berry_common", "patch_berry_rare")) {
				expect(test, !hasWild(test, biome, Identifier.withDefaultNamespace(vanilla)), biome.identifier() + "에 달콤한 열매가 남아 있다");
			}
			expect(test, hasWild(test, biome, fruits("blueberry_" + patch)) && hasWild(test, biome, fruits("raspberry_" + patch)), biome.identifier() + "에 대신 날 과일이 없다");
		}
		test.succeed();
	}

	// ---- 도우미 ----

	private static void plantStrawberry(final GameTestHelper test, final ResourceKey<Biome> biome, final int age) {
		farm(test, biome);
		test.setBlock(CROP, aged("strawberry_crop", age));
	}

	/** 우리 모드의 씨앗이면 모두 센다. */
	private static final String ANY_CROP = "";

	private static int grassSeeds(final GameTestHelper test, final String idStart) {
		return grassSeeds(test, idStart, Items.AIR);
	}

	private static int grassSeeds(final GameTestHelper test, final String idStart, final Item tool) {
		return grassSeeds(test, Blocks.SHORT_GRASS.defaultBlockState(), CROP, idStart, tool);
	}

	private static int grassSeeds(final GameTestHelper test, final BlockState grass, final BlockPos pos, final String idStart, final Item tool) {
		int seeds = 0;
		for (int i = 0; i < 3000; i++) {
			for (ItemStack stack : Block.getDrops(grass, test.getLevel(), test.absolutePos(pos), null, null, new ItemStack(tool))) {
				Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
				seeds += OurMods.has(id.getNamespace()) && id.toString().startsWith(idStart) ? 1 : 0;
			}
		}
		return seeds;
	}

	private static Identifier fruits(final String path) {
		return Identifier.fromNamespaceAndPath("orchardist", path);
	}
}
