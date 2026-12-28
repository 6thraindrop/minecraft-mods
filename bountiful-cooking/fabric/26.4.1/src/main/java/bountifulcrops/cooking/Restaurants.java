package bountifulcrops.cooking;

import bountifulcrops.cooking.mixin.StructureTemplatePoolAccessor;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

/** 마을의 식당. 이 모드의 건물 목록을 바닐라 마을의 집 목록에 더한다. 목록을 통째로 바꾸면 다른 모드의 건물이 사라지기 때문이다. */
final class Restaurants {
	private static final List<String> VILLAGES = List.of("plains", "desert", "savanna", "snowy", "taiga");

	private Restaurants() {
	}

	/** 월드의 목록을 읽은 뒤, 땅을 만들기 전에 부른다. */
	static void addTo(final MinecraftServer server) {
		Registry<StructureTemplatePool> pools = server.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL);
		for (String village : VILLAGES) {
			add(pools, "village/" + village);
			add(pools, "village/" + village + "/zombie");
		}
	}

	private static void add(final Registry<StructureTemplatePool> pools, final String village) {
		StructureTemplatePool restaurants = pools.getValue(BountifulCooking.id(village + "/restaurants"));
		StructureTemplatePool houses = pools.getValue(Identifier.withDefaultNamespace(village + "/houses"));
		if (restaurants == null || houses == null) {
			// 데이터 팩이 마을을 없앴다
			return;
		}
		StructureTemplatePoolAccessor from = (StructureTemplatePoolAccessor)restaurants;
		StructureTemplatePoolAccessor to = (StructureTemplatePoolAccessor)houses;
		List<Pair<StructurePoolElement, Integer>> all = new ArrayList<>(to.bountiful$rawTemplates());
		all.addAll(from.bountiful$rawTemplates());
		to.bountiful$setRawTemplates(List.copyOf(all));
		to.bountiful$templates().addAll(from.bountiful$templates());
	}
}
