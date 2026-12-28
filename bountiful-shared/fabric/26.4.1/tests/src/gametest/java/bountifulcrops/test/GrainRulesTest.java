package bountifulcrops.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;

/** 벼로 얕은 물 작물의 규칙을 확인한다. */
public class GrainRulesTest extends RuleTest {
	@GameTest
	public void riceNeedsShallowWater(final GameTestHelper test) {
		biome(test, Biomes.SWAMP);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		test.setBlock(SOIL, Blocks.FARMLAND);
		use(test, player, item("rice"), SOIL);
		test.assertBlockPresent(Blocks.AIR, CROP);

		paddy(test);
		test.setBlock(CROP.above(), Blocks.WATER);
		use(test, player, item("rice"), SOIL);
		test.assertBlockPresent(Blocks.WATER, CROP);

		test.setBlock(CROP.above(), Blocks.AIR);
		use(test, player, item("rice"), SOIL);
		test.assertBlockPresent(block("rice_crop"), CROP);
		test.succeed();
	}

	@GameTest
	public void riceFollowsClimate(final GameTestHelper test) {
		paddy(test);
		test.setBlock(CROP, aged("rice_crop", 0));
		biome(test, Biomes.PLAINS);
		tick(test, CROP);
		test.assertBlockPresent(Blocks.WATER, CROP);
		test.setBlock(CROP, aged("rice_crop", 0));
		biome(test, Biomes.SWAMP);
		tick(test, CROP);
		expect(test, age(test, CROP) == 7, "늪에서는 벼가 다 자라야 하는데 나이가 " + age(test, CROP));
		test.succeed();
	}

	@GameTest
	public void harvestedRiceLeavesWater(final GameTestHelper test) {
		biome(test, Biomes.SWAMP);
		paddy(test);
		test.setBlock(CROP, aged("rice_crop", 7));
		test.useBlock(CROP);
		test.assertBlockPresent(Blocks.WATER, CROP);
		// 수확물 2~4개와 다시 심을 볍씨 1개
		int rice = drops(test, item("rice"));
		expect(test, rice >= 3 && rice <= 5, "벼가 3~5개 나와야 하는데 " + rice + "개");
		test.succeed();
	}

	@GameTest
	public void uprootedRiceLeavesWater(final GameTestHelper test) {
		paddy(test);
		test.setBlock(CROP, aged("rice_crop", 3));
		test.setBlock(SOIL, Blocks.STONE);
		test.runAfterDelay(2, () -> {
			test.assertBlockPresent(Blocks.WATER, CROP);
			expect(test, drops(test, item("rice")) == 1, "덜 자란 벼는 볍씨 1개만 나와야 한다");
			test.succeed();
		});
	}

	@GameTest
	public void wildRiceBelongsToWetBiomes(final GameTestHelper test) {
		Identifier wild = Identifier.fromNamespaceAndPath("bountiful_grains", "wild_rice");
		expect(test, hasWild(test, Biomes.SWAMP, wild), "늪에 야생 벼가 있어야 한다");
		expect(test, !hasWild(test, Biomes.PLAINS, wild), "평원에는 야생 벼가 없어야 한다");
		paddy(test);
		expect(test, block("wild_rice").defaultBlockState().canSurvive(test.getLevel(), test.absolutePos(CROP)), "야생 벼는 얕은 물에서 살 수 있어야 한다");
		test.succeed();
	}

	/** 흙 웅덩이에 물 1칸을 채운다. */
	private static void paddy(final GameTestHelper test) {
		test.setBlock(SOIL, Blocks.DIRT);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockPos wall = CROP.relative(side);
			test.setBlock(wall, Blocks.DIRT);
		}
		test.setBlock(CROP, Blocks.WATER);
	}
}
