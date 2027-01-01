package bountifulcrops.test;

import bountifulcrops.core.MushroomCropBlock;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** 표고버섯으로 통나무와 배지 재배 규칙을 확인한다. */
public class MushroomRulesTest extends RuleTest {
	@GameTest
	public void spawnGrowsOnLogsAndSubstrate(final GameTestHelper test) {
		expect(test, plantOn(test, Blocks.OAK_LOG, Direction.UP), "통나무 윗면에 심을 수 있어야 한다");
		expect(test, plantOn(test, Blocks.BIRCH_LOG, Direction.EAST), "통나무 옆면에 심을 수 있어야 한다");
		expect(test, plantOn(test, block("mushroom_substrate"), Direction.UP), "버섯 배지에 심을 수 있어야 한다");
		expect(test, !plantOn(test, Blocks.OAK_LOG, Direction.DOWN), "통나무 아랫면에는 심을 수 없어야 한다");
		expect(test, !plantOn(test, Blocks.STONE, Direction.UP), "돌에는 심을 수 없어야 한다");
		test.succeed();
	}

	@GameTest(maxTicks = 20000)
	public void mushroomGrowsOnlyInDark(final GameTestHelper test) {
		test.setBlock(SOIL, Blocks.OAK_LOG);
		test.setBlock(CROP, mushroom(0, Direction.DOWN));
		tick(test, CROP);
		expect(test, mushroomAge(test) == 0, "밝은 곳에서는 버섯이 자라지 않아야 한다");

		for (Direction side : Direction.values()) {
			if (side != Direction.DOWN) {
				test.setBlock(CROP.relative(side), Blocks.STONE);
			}
		}
		whenDark(test, () -> {
			// 기다리는 동안 게임이 스스로 자라게 했을 수 있다
			test.setBlock(CROP, mushroom(0, Direction.DOWN));
			biome(test, Biomes.DESERT);
			tick(test, CROP);
			expect(test, mushroomAge(test) == 0, "어두워도 사막에서는 시들지 않고 멈춰 있어야 한다");
			biome(test, Biomes.PLAINS);
			tick(test, CROP);
			expect(test, mushroomAge(test) == MushroomCropBlock.MAX_AGE, "어두운 평원에서는 다 자라야 하는데 나이가 " + mushroomAge(test));
			test.succeed();
		});
	}

	@GameTest(maxTicks = 20000)
	public void mushroomGrowsTwiceAsFastOnSubstrate(final GameTestHelper test) {
		biome(test, Biomes.PLAINS);
		for (Direction side : Direction.values()) {
			if (side != Direction.DOWN) {
				test.setBlock(CROP.relative(side), Blocks.STONE);
			}
		}
		test.setBlock(SOIL, Blocks.OAK_LOG);
		whenDark(test, () -> {
			int onLog = growths(test);
			test.setBlock(SOIL, block("mushroom_substrate"));
			int onSubstrate = growths(test);
			double ratio = (double)onSubstrate / onLog;
			expect(test, ratio > 1.7 && ratio < 2.3, "배지에서 2배 빨리 자라야 하는데 통나무 " + onLog + "번, 배지 " + onSubstrate + "번");
			test.succeed();
		});
	}

	/** 갓 심은 버섯에 무작위 틱을 여러 번 주어 몇 번 자라는지 센다. */
	private static int growths(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		BlockPos pos = test.absolutePos(CROP);
		BlockState young = mushroom(0, Direction.DOWN);
		int grown = 0;
		for (int i = 0; i < 4 * MANY_TICKS; i++) {
			level.setBlock(pos, young, 2);
			young.randomTick(level, pos, level.getRandom());
			grown += mushroomAge(test);
		}
		return grown;
	}

	@GameTest
	public void shovelDigsSubstrateFaster(final GameTestHelper test) {
		BlockState substrate = block("mushroom_substrate").defaultBlockState();
		expect(test, new ItemStack(Items.IRON_SHOVEL).getDestroySpeed(substrate) > 1, "버섯 배지는 삽으로 더 빨리 캐져야 한다");
		test.succeed();
	}

	@GameTest
	public void substrateIsMadeFromLogs(final GameTestHelper test) {
		ItemStack substrate = craft(test, Items.OAK_LOG, Items.BIRCH_LOG, Items.OAK_LOG, Items.OAK_LOG, Items.BONE_MEAL);
		expect(test, substrate.is(item("mushroom_substrate")) && substrate.getCount() == 4, "통나무 4개와 뼛가루로 배지 4개가 나와야 하는데 " + substrate);
		expect(test, craft(test, Items.OAK_PLANKS, Items.OAK_PLANKS, Items.OAK_PLANKS, Items.OAK_PLANKS, Items.BONE_MEAL).isEmpty(), "판자로는 배지를 만들 수 없어야 한다");
		test.succeed();
	}

	@GameTest
	public void mushroomRegrowsAfterHarvest(final GameTestHelper test) {
		test.setBlock(SOIL, block("mushroom_substrate"));
		test.setBlock(CROP, mushroom(MushroomCropBlock.MAX_AGE, Direction.DOWN));
		test.useBlock(CROP);
		int dropped = drops(test, item("shiitake"));
		expect(test, dropped >= 2 && dropped <= 4, "표고버섯이 2~4개 나와야 하는데 " + dropped + "개");
		expect(test, mushroomAge(test) == MushroomCropBlock.AGE_AFTER_HARVEST, "따도 균은 남아야 한다");
		test.succeed();
	}

	@GameTest
	public void mushroomFallsWithItsLog(final GameTestHelper test) {
		test.setBlock(CROP, mushroomLogSide(test));
		test.setBlock(CROP.east(), Blocks.AIR);
		test.runAfterDelay(2, () -> {
			test.assertBlockPresent(Blocks.AIR, CROP);
			expect(test, drops(test, item("shiitake_spawn")) == 1, "통나무를 없애면 종균이 떨어져야 한다");
			test.succeed();
		});
	}

	@GameTest
	public void wildShiitakeBelongsToTemperateBiomes(final GameTestHelper test) {
		Identifier wild = Identifier.fromNamespaceAndPath("fungi_folk", "wild_shiitake");
		expect(test, hasWild(test, Biomes.FOREST, wild), "숲에 야생 표고버섯이 있어야 한다");
		expect(test, !hasWild(test, Biomes.DESERT, wild), "사막에는 야생 표고버섯이 없어야 한다");
		test.succeed();
	}

	private static BlockState mushroomLogSide(final GameTestHelper test) {
		test.setBlock(CROP.east(), Blocks.OAK_LOG);
		return mushroom(1, Direction.EAST);
	}

	/** 블록의 한 면에 종균을 심어 보고, 심어졌는지 알려준다. */
	private static boolean plantOn(final GameTestHelper test, final Block support, final Direction face) {
		BlockPos supportPos = CROP.above();
		test.setBlock(supportPos.relative(face), Blocks.AIR);
		test.setBlock(supportPos, support);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		use(test, player, item("shiitake_spawn"), supportPos, face);
		boolean planted = test.getBlockState(supportPos.relative(face)).is(block("shiitake_crop"));
		test.setBlock(supportPos.relative(face), Blocks.AIR);
		return planted;
	}

	private static BlockState mushroom(final int age, final Direction support) {
		return block("shiitake_crop").defaultBlockState().setValue(MushroomCropBlock.AGE, age).setValue(MushroomCropBlock.SUPPORT, support);
	}

	private static int mushroomAge(final GameTestHelper test) {
		return test.getBlockState(CROP).getValue(MushroomCropBlock.AGE);
	}
}
