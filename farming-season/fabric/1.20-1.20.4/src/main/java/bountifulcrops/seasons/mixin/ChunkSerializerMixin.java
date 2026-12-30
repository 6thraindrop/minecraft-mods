package bountifulcrops.seasons.mixin;

import bountifulcrops.seasons.CoverStore;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 겨울에 눈과 얼음이 생긴 자리를 청크와 함께 저장하고 읽는다. */
@Mixin(ChunkSerializer.class)
abstract class ChunkSerializerMixin {
	@Inject(method = "write", at = @At("RETURN"))
	private static void farmingSeason$save(final ServerLevel level, final ChunkAccess chunk, final CallbackInfoReturnable<CompoundTag> info) {
		if (chunk instanceof LevelChunk levelChunk) {
			CoverStore.save(levelChunk, info.getReturnValue());
		}
	}

	@Inject(method = "read", at = @At("RETURN"))
	private static void farmingSeason$load(
		final ServerLevel level, final PoiManager places, final ChunkPos pos, final CompoundTag data, final CallbackInfoReturnable<ProtoChunk> info
	) {
		if (info.getReturnValue() instanceof ImposterProtoChunk full) {
			CoverStore.load(full.getWrapped(), data);
		}
	}
}
