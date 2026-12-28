package bountifulfishing.test;

import bountifulfishing.Terrain;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;

/** 바이옴, 깊이, 높이로 지형을 나누는 규칙. */
public class TerrainTest {
	private static final Map<Terrain, List<String>> WATERS = Map.of(
		Terrain.WARM_OCEAN, List.of("warm_ocean", "lukewarm_ocean", "deep_lukewarm_ocean"),
		Terrain.OCEAN, List.of("ocean", "deep_ocean", "beach", "mushroom_fields"),
		Terrain.COLD_OCEAN, List.of("cold_ocean", "deep_cold_ocean", "stony_shore"),
		Terrain.FROZEN_OCEAN, List.of("frozen_ocean", "deep_frozen_ocean", "snowy_beach"),
		Terrain.RIVER, List.of("river", "frozen_river"),
		Terrain.SWAMP, List.of("swamp", "mangrove_swamp"),
		Terrain.JUNGLE, List.of("jungle", "sparse_jungle", "bamboo_jungle"),
		Terrain.CAVE, List.of("lush_caves", "dripstone_caves", "deep_dark", "ice_caves", "sulfur_caves")
	);
	private static final List<String> NO_TERRAIN = List.of(
		"the_end", "end_highlands", "end_midlands", "small_end_islands", "end_barrens", "nether_wastes", "crimson_forest", "warped_forest", "soul_sand_valley", "basalt_deltas"
	);

	private static void same(final GameTestHelper test, final Object actual, final Object expected, final String what) {
		test.assertTrue(expected.equals(actual), what + ": " + expected + "여야 하는데 " + actual);
	}

	@GameTest(maxTicks = 100)
	public void everyBiomeHasItsTerrain(final GameTestHelper test) {
		Map<String, Terrain> expected = new HashMap<>();
		WATERS.forEach((terrain, biomes) -> biomes.forEach(biome -> expected.put(biome, terrain)));
		int checked = 0;
		for (Holder.Reference<Biome> biome : test.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).listElements().toList()) {
			String name = biome.key().identifier().getPath();
			Terrain usual = expected.getOrDefault(name, Terrain.LAKE);
			boolean sea = usual.ordinal() <= Terrain.FROZEN_OCEAN.ordinal();
			boolean none = NO_TERRAIN.contains(name);
			same(test, Terrain.of(biome, 62, () -> true, () -> false), none ? Optional.empty() : Optional.of(usual), name + "의 얕은 물");
			same(test, Terrain.of(biome, 62, () -> true, () -> true), none ? Optional.empty() : Optional.of(sea ? Terrain.DEEP_OCEAN : usual), name + "의 깊은 물");
			same(test, Terrain.of(biome, 49, () -> false, () -> true), none ? Optional.empty() : Optional.of(Terrain.CAVE), name + "의 땅속 물");
			same(test, Terrain.of(biome, 49, () -> true, () -> false), none ? Optional.empty() : Optional.of(usual), name + "의 낮은 바깥 물");
			same(test, Terrain.of(biome, 50, () -> false, () -> false), none ? Optional.empty() : Optional.of(usual), name + "의 지붕 아래 물");
			same(
				test, Terrain.of(biome, 100, () -> true, () -> false),
				none ? Optional.empty() : Optional.of(sea || usual == Terrain.CAVE ? usual : Terrain.MOUNTAIN), name + "의 높은 물"
			);
			checked++;
		}
		test.assertTrue(checked >= 60, "바이옴을 거의 찾지 못했다: " + checked);
		test.succeed();
	}

	/** 유리 기둥 안에 물을 {@code depth}칸 채우고 맨 위 물의 자리를 돌려준다. */
	private static BlockPos well(final GameTestHelper test, final int depth) {
		for (int y = 0; y <= depth; y++) {
			for (BlockPos pos : BlockPos.betweenClosed(2, y, 2, 4, y, 4)) {
				test.setBlock(pos, Blocks.GLASS);
			}
			if (y > 0) {
				test.setBlock(new BlockPos(3, y, 3), Blocks.WATER);
			}
		}
		return new BlockPos(3, depth, 3);
	}

	private static Terrain at(final GameTestHelper test, final BlockPos pos) {
		return Terrain.at(test.getLevel(), test.absolutePos(pos)).orElseThrow();
	}

	@GameTest(maxTicks = 100)
	public void seaIsDeepFrom20Blocks(final GameTestHelper test) {
		test.setBiome(Biomes.COLD_OCEAN);
		BlockPos surface = well(test, Terrain.DEEP_WATER);
		test.runAfterDelay(20, () -> {
			// 우물이 구조물 칸보다 높으므로 맨 위의 바이옴도 바다로 바꾼다
			Fishing.fillBiome(test, surface, Biomes.COLD_OCEAN);
			same(test, at(test, surface), Terrain.DEEP_OCEAN, "20칸 깊이");
			same(test, at(test, surface.below(15)), Terrain.DEEP_OCEAN, "같은 물의 아래쪽");
			test.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
			same(test, at(test, surface), Terrain.COLD_OCEAN, "19칸 깊이");
			test.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void lowWaterUnderARoofIsACave(final GameTestHelper test) {
		test.setBiome(Biomes.RIVER);
		BlockPos surface = well(test, 2);
		test.assertTrue(test.absolutePos(surface).getY() < Terrain.CAVE_BELOW, "시험 자리가 너무 높다");
		test.runAfterDelay(20, () -> {
			same(test, at(test, surface), Terrain.RIVER, "하늘이 보이는 물");
			for (BlockPos pos : BlockPos.betweenClosed(0, 5, 0, 7, 5, 7)) {
				test.setBlock(pos, Blocks.STONE);
			}
		});
		test.runAfterDelay(60, () -> {
			same(test, at(test, surface), Terrain.CAVE, "지붕 아래의 물");
			test.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void highWaterIsAMountain(final GameTestHelper test) {
		BlockPos ground = test.absolutePos(new BlockPos(3, 0, 3));
		int rise = Terrain.MOUNTAIN_FROM - ground.getY();
		for (int y : new int[] {rise - 3, rise}) {
			BlockPos pos = new BlockPos(3, y, 3);
			for (BlockPos wall : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 0, 1))) {
				test.setBlock(wall, Blocks.GLASS);
			}
			test.setBlock(pos, Blocks.WATER);
		}
		same(test, at(test, new BlockPos(3, rise, 3)), Terrain.MOUNTAIN, "높이 100");
		same(test, at(test, new BlockPos(3, rise - 3, 3)), Terrain.LAKE, "높이 97");
		test.succeed();
	}
}
