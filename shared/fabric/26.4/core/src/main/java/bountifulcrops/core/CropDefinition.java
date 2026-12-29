package bountifulcrops.core;

import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * {@code crops.json}의 작물 하나. 파일은 tools/generate.py가 crops.csv로 만든다.
 *
 * @param logs 나무에 열매가 열리게 하는 원목의 태그. 나무가 아니면 {@code null}
 */
record CropDefinition(
	String id, Kind kind, Climate climate, Set<Season> seasons, boolean regrows, boolean separateSeed, float slowness, int nutrition, String fruit, @Nullable String logs
) {
	/** 나무의 제철은 열매가 여는 때이므로, 묘목은 겨울만 빼고 자란다. */
	private static final Set<Season> SAPLING_SEASONS = Set.of(Season.SPRING, Season.SUMMER, Season.AUTUMN, Season.RAINY, Season.DRY);

	GrowingNeeds needs() {
		return new GrowingNeeds(Set.of(this.climate), this.seasons);
	}

	GrowingNeeds saplingNeeds() {
		return new GrowingNeeds(Set.of(this.climate), SAPLING_SEASONS);
	}

	TagKey<Block> logTag() {
		return TagKey.create(Registries.BLOCK, Identifier.parse(this.logs));
	}

	enum Kind {
		FIELD, TRELLIS, WATER, MUSHROOM, TREE
	}
}
