package bountifulcrops.seasons;

import bountifulcrops.core.Season;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import org.jspecify.annotations.Nullable;

public class BountifulSeasons implements ModInitializer {
	public static final String ID = "bountiful_seasons";
	public static final GameRule<Integer> DAYS_PER_SEASON = GameRuleBuilder.forInteger(10)
		.minValue(1)
		.category(GameRuleCategory.MISC)
		.buildAndRegister(Identifier.fromNamespaceAndPath(ID, "days_per_season"));

	/** 사계절 대신 우기와 건기가 오는 바이옴. */
	public static final TagKey<Biome> TROPICS = TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath(ID, "tropics"));
	/** 땅속처럼 계절이 없는 바이옴. 작물은 기후만 맞으면 언제나 자란다. */
	static final TagKey<Biome> SEASONLESS = TagKey.create(Registries.BIOME, Identifier.fromNamespaceAndPath(ID, "seasonless"));

	/** 접속한 서버가 알려준 사계절. 플레이어의 화면 쪽에서만 쓴다. */
	static volatile @Nullable Season clientSeason;
	private @Nullable Season last;

	@Override
	public void onInitialize() {
		Season.setCalendar(BountifulSeasons::seasonAt);
		WinterCover.register();
		PayloadTypeRegistry.clientboundPlay().register(SeasonPayload.TYPE, SeasonPayload.CODEC);
		ServerLifecycleEvents.SERVER_STARTED.register(server -> this.last = null);
		ServerTickEvents.END_SERVER_TICK.register(this::sendChanges);
		ServerPlayConnectionEvents.JOIN.register((listener, sender, server) -> send(listener.player, SeasonClock.of(server.overworld()).season()));
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("season").executes(c -> {
			ServerLevel level = c.getSource().getLevel();
			BlockPos pos = BlockPos.containing(c.getSource().getPosition());
			if (seasonAt(level, pos) == null) {
				c.getSource().sendSuccess(() -> Component.translatable("commands.bountiful_seasons.season.none"), false);
				return -1;
			}
			SeasonClock now = SeasonClock.at(level, pos);
			c.getSource().sendSuccess(() -> Component.translatable("commands.bountiful_seasons.season", now.season().displayName(), now.day(), now.length()), false);
			return now.season().ordinal();
		})));
	}

	/** 네더와 엔드처럼 날씨가 없는 차원에는 계절도 없다. */
	static @Nullable Season seasonAt(final Level level, final BlockPos pos) {
		if (!level.canHaveWeather() || level.getBiome(pos).is(SEASONLESS)) {
			return null;
		}
		Season season = level instanceof ServerLevel serverLevel ? SeasonClock.of(serverLevel).season() : clientSeason;
		return season != null && isTropical(level, pos) ? season.inTropics() : season;
	}

	static boolean isTropical(final Level level, final BlockPos pos) {
		return level.getBiome(pos).is(TROPICS);
	}

	/** 색과 눈을 바꿀 수 있도록 계절이 바뀐 것을 플레이어의 게임에 알린다. 채팅으로는 알리지 않는다. */
	private void sendChanges(final MinecraftServer server) {
		Season now = SeasonClock.of(server.overworld()).season();
		if (this.last != null && this.last != now) {
			server.getPlayerList().getPlayers().forEach(player -> send(player, now));
		}
		this.last = now;
	}

	private static void send(final ServerPlayer player, final Season season) {
		ServerPlayNetworking.send(player, new SeasonPayload(season));
	}
}
