package bountifulcrops.seasons.mixin;

import bountifulcrops.seasons.BountifulSeasonsClient;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import net.minecraft.client.color.block.BlockTintCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ColorResolver;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 자작나무 잎의 색도 풀과 나뭇잎처럼 둘레의 바이옴과 섞는다. */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
	@Shadow
	@Final
	private Object2ObjectArrayMap<ColorResolver, BlockTintCache> tintCaches;

	@Shadow
	public abstract int calculateBlockTint(BlockPos pos, ColorResolver resolver);

	@Inject(method = "<init>", at = @At("TAIL"))
	private void farmingSeason$addBirch(final CallbackInfo info) {
		this.tintCaches.put(BountifulSeasonsClient.BIRCH_LEAVES, new BlockTintCache(pos -> this.calculateBlockTint(pos, BountifulSeasonsClient.BIRCH_LEAVES)));
	}
}
