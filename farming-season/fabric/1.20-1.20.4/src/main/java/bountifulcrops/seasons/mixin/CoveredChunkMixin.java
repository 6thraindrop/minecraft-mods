package bountifulcrops.seasons.mixin;

import bountifulcrops.seasons.CoverStore;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** 청크마다 겨울에 눈과 얼음이 생긴 자리를 들고 있게 한다. */
@Mixin(LevelChunk.class)
abstract class CoveredChunkMixin implements CoverStore.Holder {
	@Unique
	private @Nullable LongOpenHashSet farmingSeason$covered;

	@Override
	public @Nullable LongOpenHashSet farmingSeason$covered() {
		return this.farmingSeason$covered;
	}

	@Override
	public void farmingSeason$setCovered(final @Nullable LongOpenHashSet covered) {
		this.farmingSeason$covered = covered;
	}
}
