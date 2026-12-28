package bountifulfishing;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/** 해초가 잘 자라는 바다와 제철. 제철은 계절 모드가 있을 때만 따진다. */
public record Habitat(List<Terrain> terrains, Set<String> seasons) {
	/** 무작위 틱마다 한 단계 자랄 확률. */
	private static final float AT_HOME = 1 / 5.0F;
	private static final float ELSEWHERE = 1 / 15.0F;
	private static final float IN_SEASON = 1.5F;
	private static final float OUT_OF_SEASON = 0.5F;

	static Habitat of(final JsonObject seaweed) {
		return new Habitat(
			Terrain.list(seaweed.getAsJsonArray("terrains")),
			seaweed.getAsJsonArray("seasons").asList().stream().map(season -> season.getAsString()).collect(Collectors.toUnmodifiableSet())
		);
	}

	/** 깊은 바다인지는 물의 깊이로 정하므로 바이옴만으로는 모른다. 깊은 물에서도 물 위에 띄워 기를 수 있으므로 여기서는 깊이를 따지지 않는다. */
	public boolean fits(final Holder<Biome> biome) {
		return Terrain.of(biome, Terrain.MOUNTAIN_FROM - 1, () -> true, () -> false).filter(this.terrains::contains).isPresent();
	}

	public float growthChance(final Level level, final BlockPos pos) {
		float chance = this.fits(level.getBiome(pos)) ? AT_HOME : ELSEWHERE;
		String season = Seasons.at(level, pos);
		return season == null ? chance : chance * (this.seasons.contains(season) ? IN_SEASON : OUT_OF_SEASON);
	}
}
