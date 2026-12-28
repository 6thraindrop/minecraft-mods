package bountifulfishing;

import com.google.gson.JsonArray;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/** 물고기가 달라지는 지형. 바이옴 목록은 데이터 태그 {@code bountiful_fishing:water/<이름>}에 있다. */
public enum Terrain {
	WARM_OCEAN, OCEAN, COLD_OCEAN, FROZEN_OCEAN, DEEP_OCEAN, RIVER, LAKE, SWAMP, JUNGLE, MOUNTAIN, CAVE;

	/** 물이 이만큼 이어지면 깊은 바다다. 바닐라의 보통 바다는 15칸, 깊은 바다는 25칸 안팎이다. */
	public static final int DEEP_WATER = 20;
	/** 하늘이 보이지 않는 물이 이 높이보다 낮으면 동굴이다. */
	public static final int CAVE_BELOW = 50;
	public static final int MOUNTAIN_FROM = 100;

	/** 보통 바다의 태그에는 다른 모드의 바다가 모두 들어가므로 마지막에 본다. */
	private static final List<Terrain> SEAS = List.of(WARM_OCEAN, COLD_OCEAN, FROZEN_OCEAN, OCEAN);
	private static final List<Terrain> FRESH_WATERS = List.of(RIVER, SWAMP, JUNGLE);

	private final TagKey<Biome> biomes = TagKey.create(Registries.BIOME, BountifulFishing.id("water/" + this.id()));

	private String id() {
		return this.name().toLowerCase(Locale.ROOT);
	}

	/** 생성기가 만든 목록에 적힌 지형들. */
	static List<Terrain> list(final JsonArray names) {
		return names.asList().stream().map(name -> valueOf(Fish.upper(name))).toList();
	}

	/** {@code pos}에 있는 물의 지형. 이어진 물의 맨 위에서 따지므로 물속 어디를 물어도 같다. 네더와 엔드에는 지형이 없다. */
	public static Optional<Terrain> at(final Level level, final BlockPos pos) {
		BlockPos.MutableBlockPos surface = pos.mutable();
		while (isWater(level, surface.above())) {
			surface.move(0, 1, 0);
		}
		return of(level.getBiome(surface), surface.getY(), () -> level.canSeeSky(surface.above()), () -> isDeep(level, surface));
	}

	public static Optional<Terrain> of(final Holder<Biome> biome, final int y, final BooleanSupplier seesSky, final BooleanSupplier isDeep) {
		if (biome.is(BiomeTags.IS_END) || biome.is(BiomeTags.IS_NETHER)) {
			return Optional.empty();
		}
		if (biome.is(CAVE.biomes) || y < CAVE_BELOW && !seesSky.getAsBoolean()) {
			return Optional.of(CAVE);
		}
		Optional<Terrain> sea = SEAS.stream().filter(terrain -> biome.is(terrain.biomes)).findFirst();
		if (sea.isPresent()) {
			return isDeep.getAsBoolean() ? Optional.of(DEEP_OCEAN) : sea;
		}
		if (y >= MOUNTAIN_FROM) {
			return Optional.of(MOUNTAIN);
		}
		return FRESH_WATERS.stream().filter(terrain -> biome.is(terrain.biomes)).findFirst().or(() -> Optional.of(LAKE));
	}

	private static boolean isDeep(final Level level, final BlockPos surface) {
		for (int depth = 1; depth < DEEP_WATER; depth++) {
			if (!isWater(level, surface.below(depth))) {
				return false;
			}
		}
		return true;
	}

	private static boolean isWater(final Level level, final BlockPos pos) {
		return level.getFluidState(pos).is(FluidTags.WATER);
	}
}
