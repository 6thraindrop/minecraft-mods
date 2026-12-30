package bountifulcrops.seasons;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/** 겨울에 눈과 얼음이 생긴 자리를 청크와 함께 저장한다. */
final class CoverStore {
	static final AttachmentType<LongOpenHashSet> COVERED = AttachmentRegistry.createPersistent(
		ResourceLocation.fromNamespaceAndPath(BountifulSeasons.ID, "winter_cover"),
		Codec.LONG_STREAM.xmap(positions -> new LongOpenHashSet(positions.toArray()), LongOpenHashSet::longStream)
	);

	private CoverStore() {
	}

	/** 게임이 월드를 읽기 전에 불러서 저장 형식을 알린다. */
	static void register() {
	}

	static @Nullable LongOpenHashSet get(final LevelChunk chunk) {
		return chunk.getAttached(COVERED);
	}

	static LongOpenHashSet getOrCreate(final LevelChunk chunk) {
		return chunk.getAttachedOrSet(COVERED, new LongOpenHashSet());
	}

	static void remove(final LevelChunk chunk) {
		chunk.removeAttached(COVERED);
	}
}
