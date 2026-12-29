package bountifulcrops.test;

import java.util.Map;

/** 함께 시험하는 모드의 폴더와 모드 ID. */
public final class OurMods {
	private static final Map<String, String> IDS = Map.ofEntries(
		Map.entry("core", "shared_soil"),
		Map.entry("climate", "picky_climate"),
		Map.entry("fruits", "orchardist"),
		Map.entry("vegetables", "garden_patch"),
		Map.entry("grains", "gain_grains"),
		Map.entry("herbs", "spice_route"),
		Map.entry("mushrooms", "fungi_folk"),
		Map.entry("others", "cash_crops"),
		Map.entry("seasons", "farming_season"),
		Map.entry("irrigation", "aquaworks"),
		Map.entry("cooking", "thousand_dishes"),
		Map.entry("fishing", "bountiful_seas")
	);

	private OurMods() {
	}

	public static String id(final String folder) {
		return IDS.get(folder);
	}

	public static boolean has(final String namespace) {
		return IDS.containsValue(namespace);
	}
}
