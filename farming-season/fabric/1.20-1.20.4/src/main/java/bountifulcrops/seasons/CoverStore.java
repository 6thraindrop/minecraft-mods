package bountifulcrops.seasons;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/** 겨울에 눈과 얼음이 생긴 자리를 청크와 함께 저장한다. 1.20.2와 1.20.3의 Fabric에는 청크에 정보를 붙이는 기능이 없어서 직접 한다. */
public final class CoverStore {
	/** {@link LevelChunk}가 구현한다. */
	public interface Holder {
		@Nullable LongOpenHashSet farmingSeason$covered();

		void farmingSeason$setCovered(@Nullable LongOpenHashSet covered);
	}

	private static final String TAG = BountifulSeasons.ID + ":winter_cover";

	private CoverStore() {
	}

	static void register() {
	}

	static @Nullable LongOpenHashSet get(final LevelChunk chunk) {
		return ((Holder)chunk).farmingSeason$covered();
	}

	static LongOpenHashSet getOrCreate(final LevelChunk chunk) {
		LongOpenHashSet covered = get(chunk);
		if (covered == null) {
			covered = new LongOpenHashSet();
			((Holder)chunk).farmingSeason$setCovered(covered);
		}
		return covered;
	}

	static void remove(final LevelChunk chunk) {
		((Holder)chunk).farmingSeason$setCovered(null);
	}

	public static void save(final LevelChunk chunk, final CompoundTag data) {
		LongOpenHashSet covered = get(chunk);
		if (covered != null) {
			data.putLongArray(TAG, covered.toLongArray());
		}
	}

	public static void load(final LevelChunk chunk, final CompoundTag data) {
		long[] covered = data.getLongArray(TAG);
		if (covered.length > 0) {
			((Holder)chunk).farmingSeason$setCovered(new LongOpenHashSet(covered));
		}
	}
}
