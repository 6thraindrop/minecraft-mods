package bountifulcrops.seasons;

import bountifulcrops.core.Season;
import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

/** 겨울에만 쌓이는 눈과 얼음. 어디에 생겼는지 청크에 적어 두고, 겨울이 끝나면 그 자리만 녹인다. 사람이 놓거나 더 쌓은 눈과 얼음은 그대로 둔다. */
public final class WinterCover {
	/** 원래는 비가 오지만 겨울에는 눈이 오는 바이옴. */
	public static final TagKey<Biome> SNOWS_IN_WINTER =
		TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath(BountifulSeasons.ID, "snows_in_winter"));
	static final AttachmentType<LongOpenHashSet> COVERED = AttachmentRegistry.createPersistent(
		Identifier.fromNamespaceAndPath(BountifulSeasons.ID, "winter_cover"),
		Codec.LONG_STREAM.xmap(positions -> new LongOpenHashSet(positions.toArray()), LongOpenHashSet::longStream)
	);

	private WinterCover() {
	}

	static void register() {
	}

	public static boolean isSnowSeason(final Level level, final BlockPos pos) {
		return Season.at(level, pos) == Season.WINTER && level.getBiome(pos).is(SNOWS_IN_WINTER);
	}

	public static boolean isCovered(final ServerLevel level, final BlockPos pos) {
		LongOpenHashSet covered = level.getChunkAt(pos).getAttached(COVERED);
		return covered != null && covered.contains(pos.asLong());
	}

	/** 게임이 눈이나 얼음을 놓은 뒤에 부른다. 겨울이라서 생긴 것만 적고, 그 위에 더 쌓인 눈도 이어서 적는다. */
	public static void placed(final ServerLevel level, final BlockPos pos, final BlockState before, final boolean wasCovered) {
		if ((wasCovered || !before.is(Blocks.SNOW)) && isSnowSeason(level, pos) && level.getBiome(pos).value().warmEnoughToRain(pos, level.getSeaLevel())) {
			LevelChunk chunk = level.getChunkAt(pos);
			chunk.getAttachedOrSet(COVERED, new LongOpenHashSet()).add(pos.asLong());
			chunk.markUnsaved();
		}
	}

	/** 눈이나 얼음이 없어지거나 달라졌을 때 부른다. 그 자리에 사람이 새로 놓은 것까지 녹이지 않도록 잊는다. */
	public static void forget(final LevelChunk chunk, final BlockPos pos) {
		LongOpenHashSet covered = chunk.getAttached(COVERED);
		if (covered == null || !covered.remove(pos.asLong())) {
			return;
		}
		if (covered.isEmpty()) {
			chunk.removeAttached(COVERED);
		}
		chunk.markUnsaved();
	}

	/** 겨울이 아니면 적어 둔 자리를 하나 녹인다. 눈이 쌓이는 것과 같은 빠르기로 불린다. */
	public static void meltOne(final ServerLevel level, final BlockPos inChunk) {
		LevelChunk chunk = level.getChunkAt(inChunk);
		LongOpenHashSet covered = chunk.getAttached(COVERED);
		if (covered == null) {
			return;
		}
		BlockPos pos = BlockPos.of(covered.iterator().nextLong());
		if (Season.at(level, pos) == Season.WINTER) {
			return;
		}
		BlockState state = level.getBlockState(pos);
		if (state.is(Blocks.SNOW)) {
			level.removeBlock(pos, false);
		} else if (state.is(Blocks.ICE)) {
			level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
		}
		forget(chunk, pos);
	}
}
