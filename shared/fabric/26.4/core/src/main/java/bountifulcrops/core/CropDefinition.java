package bountifulcrops.core;

import java.util.Set;

/** {@code crops.json}의 작물 하나. 파일은 tools/generate.py가 crops.csv로 만든다. */
record CropDefinition(String id, Kind kind, Climate climate, Set<Season> seasons, boolean regrows, boolean separateSeed, float slowness, int nutrition, String fruit) {
	/** 나무의 제철은 열매가 여는 때이므로, 묘목은 겨울만 빼고 자란다. */
	private static final Set<Season> SAPLING_SEASONS = Set.of(Season.SPRING, Season.SUMMER, Season.AUTUMN, Season.RAINY, Season.DRY);

	GrowingNeeds needs() {
		return new GrowingNeeds(Set.of(this.climate), this.seasons);
	}

	GrowingNeeds saplingNeeds() {
		return new GrowingNeeds(Set.of(this.climate), SAPLING_SEASONS);
	}

	enum Kind {
		FIELD, TRELLIS, WATER, MUSHROOM, TREE
	}
}
