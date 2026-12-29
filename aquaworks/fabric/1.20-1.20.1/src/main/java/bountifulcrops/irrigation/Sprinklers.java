package bountifulcrops.irrigation;

import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/** 어떤 칸에 물을 뿌리고 있는 스프링클러를 찾는다. */
public final class Sprinklers {
	private static final Comparator<SprinklerBlockEntity> FASTEST_FIRST =
		Comparator.comparing(SprinklerBlockEntity::extraGrowth).reversed().thenComparing(SprinklerBlockEntity::getBlockPos);

	private Sprinklers() {
	}

	public static boolean isWatered(final ServerLevel level, final BlockPos pos) {
		return find(level, pos, false) != null;
	}

	/** 여러 대가 닿으면 작물을 가장 빨리 키우는 한 대. 빠르기가 같아도 언제나 같은 한 대를 고른다. */
	static @Nullable SprinklerBlockEntity fastest(final ServerLevel level, final BlockPos pos) {
		return find(level, pos, true);
	}

	private static @Nullable SprinklerBlockEntity find(final ServerLevel level, final BlockPos pos, final boolean fastest) {
		SprinklerBlockEntity found = null;
		int lastX = SectionPos.blockToSectionCoord(pos.getX() + Spray.FARTHEST);
		int lastZ = SectionPos.blockToSectionCoord(pos.getZ() + Spray.FARTHEST);
		for (int x = SectionPos.blockToSectionCoord(pos.getX() - Spray.FARTHEST); x <= lastX; x++) {
			for (int z = SectionPos.blockToSectionCoord(pos.getZ() - Spray.FARTHEST); z <= lastZ; z++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
				if (chunk == null) {
					continue;
				}
				for (BlockEntity entity : chunk.getBlockEntities().values()) {
					if (entity instanceof SprinklerBlockEntity sprinkler
						&& sprinkler.isSpraying()
						&& (found == null || FASTEST_FIRST.compare(sprinkler, found) < 0)
						&& sprinkler.spray().reaches(level, pos)) {
						if (!fastest) {
							return sprinkler;
						}
						found = sprinkler;
					}
				}
			}
		}
		return found;
	}
}
