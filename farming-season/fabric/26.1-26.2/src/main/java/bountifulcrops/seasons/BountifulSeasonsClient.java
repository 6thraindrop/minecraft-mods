package bountifulcrops.seasons;

import bountifulcrops.core.Season;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ColorResolverRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public class BountifulSeasonsClient implements ClientModInitializer {
	private static final int BIRCH = -8345771;
	private static final ColorResolver BIRCH_LEAVES = (biome, x, z) -> SeasonColors.foliage(BIRCH, biome);

	@Override
	public void onInitializeClient() {
		ClientPlayNetworking.registerGlobalReceiver(SeasonPayload.TYPE, (payload, context) -> {
			Season before = BountifulSeasons.clientSeason;
			Registry<Biome> biomes = context.player().registryAccess().lookupOrThrow(Registries.BIOME);
			SeasonColors.tropics = biomesIn(biomes, BountifulSeasons.TROPICS);
			SeasonColors.seasonless = biomesIn(biomes, BountifulSeasons.SEASONLESS);
			// 땅을 그리는 스레드가 새 계절을 볼 때는 바이옴 목록이 이미 있어야 한다
			BountifulSeasons.clientSeason = payload.season();
			if (before != payload.season()) {
				// 이미 그려 둔 땅의 색을 새 계절에 맞춰 다시 그린다
				redraw(context.client());
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> {
			BountifulSeasons.clientSeason = null;
			SeasonColors.tropics = Set.of();
			SeasonColors.seasonless = Set.of();
		});
		// 이 모드가 없는 서버에 접속하면 계절이 없는 것으로 본다
		Season.setCalendar(new Season.Calendar() {
			@Override
			public @Nullable Season seasonAt(final Level level, final BlockPos pos) {
				return BountifulSeasons.seasonAt(level, pos);
			}

			@Override
			public boolean isRunning() {
				return BountifulSeasons.clientSeason != null;
			}
		});
		// 자작나무 잎은 바이옴과 관계없이 한 가지 색이라 따로 바꾼다
		ColorResolverRegistry.register(BIRCH_LEAVES);
		BlockColorRegistry.register(List.of(new BlockTintSource() {
			@Override
			public int color(final BlockState state) {
				return BIRCH;
			}

			@Override
			public int colorInWorld(final BlockState state, final BlockAndTintGetter level, final BlockPos pos) {
				return level.getBlockTint(pos, BIRCH_LEAVES);
			}
		}), Blocks.BIRCH_LEAVES);
	}

	/** 26.1에서는 이 함수가 다른 클래스에 있다. */
	private static void redraw(final Minecraft client) {
		try {
			client.levelExtractor.allChanged();
		} catch (NoSuchFieldError before) {
			try {
				LevelRenderer.class.getMethod("allChanged").invoke(client.levelRenderer);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		}
	}

	private static Set<Biome> biomesIn(final Registry<Biome> biomes, final TagKey<Biome> tag) {
		return biomes.get(tag).map(found -> found.stream().map(Holder::value).collect(Collectors.toUnmodifiableSet())).orElse(Set.of());
	}
}
