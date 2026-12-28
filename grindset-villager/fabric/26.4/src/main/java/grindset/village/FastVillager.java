package grindset.village;

import grindset.mixin.SectionStorageInvoker;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiSection;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.Villager;

/** 모든 주민의 계산 가운데 비싼 것을, 바닐라와 결과가 똑같게 더 빨리 한다. */
public final class FastVillager {
	/** 속도와 결과를 바닐라와 견줄 때만 끈다. */
	public static boolean enabled = true;

	private FastVillager() {
	}

	/**
	 * {@link PoiManager#findAllClosestFirstWithType}와 같다. 바닐라는 닿지 않는 청크와 높이의 구역까지 모두 뒤진 뒤
	 * 거리로 거르지만, 여기서는 범위에 걸치는 구역만 본다. 거르는 함수는 부를 때마다 기억이 바뀌므로 부르는 순서도 같아야 한다.
	 */
	public static Stream<Pair<Holder<PoiType>, BlockPos>> findClosestFirst(
		final PoiManager manager, final ServerLevel level, final Predicate<Holder<PoiType>> type, final Predicate<BlockPos> filter,
		final BlockPos center, final int radius, final PoiManager.Occupancy occupancy
	) {
		@SuppressWarnings("unchecked")
		SectionStorageInvoker<PoiSection> sections = (SectionStorageInvoker<PoiSection>)manager;
		int chunkRadius = Math.floorDiv(radius, 16) + 1;
		int chunkX = SectionPos.blockToSectionCoord(center.getX());
		int chunkZ = SectionPos.blockToSectionCoord(center.getZ());
		int lowest = level.getMinSectionY();
		int bottom = Math.max(lowest, SectionPos.blockToSectionCoord(center.getY() - radius));
		int top = Math.min(level.getMaxSectionY(), SectionPos.blockToSectionCoord(center.getY() + radius));
		List<Pair<Holder<PoiType>, BlockPos>> found = new ArrayList<>();
		for (int z = chunkZ - chunkRadius; z <= chunkZ + chunkRadius; z++) {
			for (int x = chunkX - chunkRadius; x <= chunkX + chunkRadius; x++) {
				// 바닐라처럼 아직 읽지 않은 청크는 범위 밖이어도 읽어 둔다. 한 구역만 물어도 청크 전체를 읽는다.
				sections.grindset$getOrLoad(SectionPos.asLong(x, lowest, z));
				long dx = distanceToSection(center.getX(), x);
				long dz = distanceToSection(center.getZ(), z);
				if (dx * dx + dz * dz > (long)radius * radius) {
					continue;
				}

				for (int y = bottom; y <= top; y++) {
					Optional<PoiSection> section = sections.grindset$getOrLoad(SectionPos.asLong(x, y, z));
					if (section.isPresent()) {
						section.get().getRecords(type, occupancy).forEach(record -> {
							BlockPos pos = record.getPos();
							if (pos.distSqr(center) <= radius * radius && filter.test(pos)) {
								found.add(Pair.of(record.getPoiType(), pos));
							}
						});
					}
				}
			}
		}

		found.sort(Comparator.comparingDouble(pair -> pair.getSecond().distSqr(center)));
		return found.stream();
	}

	private static int distanceToSection(final int block, final int section) {
		int from = SectionPos.sectionToBlockCoord(section);
		return Math.max(0, Math.max(from - block, block - (from + 15)));
	}

	/** 같은 작업대를 가진 주민이 가까이에 있으면 경험이 적은 쪽이 놓는다. 매 틱 하므로 작업대가 같은지부터 본다. */
	public static void settleJobSite(final ServerLevel level, final Villager body, final GlobalPos site, final List<LivingEntity> nearby) {
		Holder<PoiType> type = null;
		Villager winner = body;
		for (LivingEntity entity : nearby) {
			if (!(entity instanceof Villager other) || other == body || !other.isAlive()) {
				continue;
			}

			GlobalPos otherSite = other.getBrain().getMemory(MemoryModuleType.JOB_SITE).orElse(null);
			if (otherSite == null || !otherSite.pos().equals(site.pos()) || otherSite.dimension() != site.dimension()) {
				continue;
			}

			if (type == null) {
				type = level.getPoiManager().getType(site.pos()).orElse(null);
				if (type == null) {
					return;
				}
			}

			if (other.getVillagerData().profession().value().heldJobSite().test(type)) {
				boolean keeps = winner.getVillagerXp() > other.getVillagerXp();
				(keeps ? other : winner).getBrain().eraseMemory(MemoryModuleType.JOB_SITE);
				winner = keeps ? winner : other;
			}
		}
	}
}
