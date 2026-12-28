package bountifulcrops.seasons;

import bountifulcrops.core.Season;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/** 계절 모드 안쪽의 색과 저장을 확인한다. 색 그림은 게임 화면에서만 읽히므로 색이 정해진 바이옴으로 본다. */
public class SeasonColorTest {
	@GameTest
	public void colorsFollowSeasons(final GameTestHelper test) {
		// 벚나무 숲은 풀과 잎 색이 바이옴 데이터에 적혀 있다
		Set<Integer> grass = new HashSet<>();
		Set<Integer> foliage = new HashSet<>();
		int usual = biome(test, Biomes.CHERRY_GROVE).getGrassColor(0, 0);
		try {
			for (Season season : SeasonClock.YEAR) {
				BountifulSeasons.clientSeason = season;
				grass.add(biome(test, Biomes.CHERRY_GROVE).getGrassColor(0, 0));
				foliage.add(biome(test, Biomes.CHERRY_GROVE).getFoliageColor());
				if (season == Season.SUMMER) {
					test.assertTrue(biome(test, Biomes.CHERRY_GROVE).getGrassColor(0, 0) == usual, Component.literal("여름은 원래 색이어야 한다"));
				}
			}
			Biome savanna = biome(test, Biomes.SAVANNA);
			SeasonColors.tropics = Set.of(savanna);
			BountifulSeasons.clientSeason = Season.SUMMER;
			int rainy = SeasonColors.grass(0xFF808080, savanna);
			test.assertTrue(SeasonColors.grass(123, biome(test, Biomes.DESERT)) == 123, Component.literal("사막은 색이 그대로여야 한다"));
			BountifulSeasons.clientSeason = Season.AUTUMN;
			test.assertTrue(SeasonColors.grass(0xFF808080, savanna) == rainy, Component.literal("열대는 여름과 가을이 같은 우기여야 한다"));
			BountifulSeasons.clientSeason = Season.WINTER;
			Biome caves = biome(test, Biomes.LUSH_CAVES);
			SeasonColors.seasonless = Set.of(caves);
			test.assertTrue(SeasonColors.grass(123, caves) == 123, Component.literal("계절이 없는 바이옴은 색이 그대로여야 한다"));
			test.assertTrue(SeasonColors.grass(0xFF808080, savanna) != rainy, Component.literal("건기와 우기는 풀 색이 달라야 한다"));
			test.assertTrue(SeasonColors.grass(123, biome(test, Biomes.DESERT)) == 123, Component.literal("사막은 색이 그대로여야 한다"));
		} finally {
			BountifulSeasons.clientSeason = null;
			SeasonColors.tropics = Set.of();
			SeasonColors.seasonless = Set.of();
		}
		test.assertTrue(grass.size() == 4 && foliage.size() == 4, Component.literal("계절마다 풀과 잎 색이 달라야 한다"));
		test.succeed();
	}

	@GameTest
	public void winterCoverSurvivesSaving(final GameTestHelper test) {
		LongOpenHashSet cover = new LongOpenHashSet(new long[] {BlockPos.asLong(-5, 63, 1200), BlockPos.asLong(7, -12, -9)});
		Tag saved = WinterCover.COVERED.persistenceCodec().encodeStart(NbtOps.INSTANCE, cover).getOrThrow();
		LongOpenHashSet loaded = WinterCover.COVERED.persistenceCodec().parse(NbtOps.INSTANCE, saved).getOrThrow();
		test.assertTrue(loaded.equals(cover), Component.literal("저장한 눈과 얼음 자리를 그대로 다시 읽어야 한다"));
		test.succeed();
	}

	private static Biome biome(final GameTestHelper test, final ResourceKey<Biome> key) {
		return test.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(key).value();
	}
}
