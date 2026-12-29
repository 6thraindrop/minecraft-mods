package bountifulcrops.core;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.phys.BlockHitResult;

/** 바닐라 작물에도 기후, 제철, 우클릭 수확 규칙을 적용한다. 기본은 꺼져 있고 게임 규칙으로 켠다. */
public final class VanillaCrops {
	public static final GameRule<Boolean> ENABLED = GameRuleBuilder.forBoolean(false)
		.category(GameRuleCategory.MISC)
		.buildAndRegister(Identifier.fromNamespaceAndPath(BountifulCore.ID, "vanilla_crop_rules"));

	/** 바닐라 마을 밭의 작물이 그 마을의 기후와 맞도록 정했다. */
	private static final Map<Block, GrowingNeeds> NEEDS = Map.of(
		Blocks.WHEAT, needs(Set.of(Climate.TEMPERATE, Climate.COLD, Climate.DRY), Season.SPRING, Season.SUMMER, Season.AUTUMN),
		Blocks.CARROTS, needs(Set.of(Climate.TEMPERATE, Climate.COLD), Season.SPRING, Season.AUTUMN),
		Blocks.POTATOES, needs(Set.of(Climate.TEMPERATE, Climate.COLD), Season.SPRING, Season.SUMMER),
		Blocks.BEETROOTS, needs(Set.of(Climate.TEMPERATE, Climate.COLD, Climate.DRY), Season.AUTUMN, Season.WINTER),
		Blocks.PUMPKIN_STEM, needs(Set.of(Climate.TEMPERATE, Climate.COLD), Season.SUMMER, Season.AUTUMN),
		Blocks.MELON_STEM, needs(Set.of(Climate.TEMPERATE, Climate.HOT, Climate.DRY), Season.SUMMER),
		Blocks.SWEET_BERRY_BUSH, needs(Set.of(Climate.COLD), Season.SUMMER, Season.AUTUMN),
		Blocks.COCOA, needs(Set.of(Climate.HOT), Season.SUMMER, Season.AUTUMN)
	);

	/** 26.3까지와 26.4부터가 SoundEvents에 다른 형식으로 들어 있어서 이름으로 찾는다. */
	private static final SoundEvent BREAK_SOUND = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.withDefaultNamespace("block.crop.break"));

	/** 접속한 서버가 알려준 규칙. 플레이어의 화면 쪽에서만 쓴다. */
	static volatile boolean enabledOnServer;
	/** 플레이어에게 마지막으로 알린 규칙. */
	private static boolean announced;

	private VanillaCrops() {
	}

	/** 열대에서는 제철에 맞는 우기와 건기에 자란다. */
	private static GrowingNeeds needs(final Set<Climate> climates, final Season... seasons) {
		return new GrowingNeeds(climates, Stream.of(seasons).flatMap(season -> Stream.of(season, season.inTropics())).collect(Collectors.toUnmodifiableSet()));
	}

	static void register() {
		UseBlockCallback.EVENT.register(VanillaCrops::harvest);
		PayloadTypeRegistry.clientboundPlay().register(VanillaRulesPayload.TYPE, VanillaRulesPayload.CODEC);
		ServerPlayConnectionEvents.JOIN.register((listener, sender, server) -> ServerPlayNetworking.send(listener.player, new VanillaRulesPayload(isEnabled(server.overworld()))));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			boolean enabled = isEnabled(server.overworld());
			if (enabled != announced) {
				announced = enabled;
				server.getPlayerList().getPlayers().forEach(player -> ServerPlayNetworking.send(player, new VanillaRulesPayload(enabled)));
			}
		});
	}

	private static boolean isEnabled(final Level level) {
		return level instanceof ServerLevel serverLevel ? serverLevel.getGameRules().get(ENABLED) : enabledOnServer;
	}

	/** 기후나 제철이 맞지 않아 자라지 못하는 바닐라 작물인지 본다. */
	public static boolean isBlocked(final LevelReader level, final BlockPos pos, final BlockState state) {
		GrowingNeeds needs = NEEDS.get(state.getBlock());
		return needs != null && level instanceof Level realLevel && isEnabled(realLevel) && !Growing.canGrow(level, pos, needs);
	}

	/** {@link #isBlocked}인 밭작물이 살 수 없는 곳에 있으면 시들게 한다. 막힌 작물은 온실 밖에 있으므로 온실은 다시 찾지 않는다. 달콤한 열매 덤불과 나무에 열리는 코코아는 시들지 않는다. */
	public static void witherIfUnsuited(final ServerLevel level, final BlockPos pos, final BlockState state, final RandomSource random) {
		GrowingNeeds needs = NEEDS.get(state.getBlock());
		if (needs != null && canWither(state) && !Growing.canSurviveOutside(level, pos, needs) && Growing.withersNow(random)) {
			level.setBlockAndUpdate(pos, BountifulCore.WITHERED_CROP.defaultBlockState());
		}
	}

	private static boolean canWither(final BlockState state) {
		return state.getBlock() instanceof CropBlock || state.getBlock() instanceof StemBlock;
	}

	/** 이 바닐라 작물을 여기에 심으면 시드는지 본다. */
	static boolean wouldWither(final LevelReader level, final BlockPos pos, final BlockState state) {
		GrowingNeeds needs = NEEDS.get(state.getBlock());
		return needs != null && canWither(state) && level instanceof Level realLevel && isEnabled(realLevel) && !Growing.canSurvive(level, pos, needs);
	}

	/** 밀, 당근, 감자, 비트는 한 번 수확하면 없어지고 코코아는 다시 열린다. 달콤한 열매는 바닐라에 이미 있는 수확을 쓴다. */
	private static InteractionResult harvest(final Player player, final Level level, final InteractionHand hand, final BlockHitResult hit) {
		BlockPos pos = hit.getBlockPos();
		if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || player.isSecondaryUseActive() || !isEnabled(level)) {
			return InteractionResult.PASS;
		}
		BlockState state = level.getBlockState(pos);
		BlockState after = afterHarvest(state);
		if (after == null) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel serverLevel) {
			Block.getDrops(state, serverLevel, pos, null, player, ItemStack.EMPTY).forEach(stack -> Block.popResource(level, pos, stack));
			level.playSound(null, pos, BREAK_SOUND, SoundSource.BLOCKS, 1.0F, 1.0F);
			level.setBlock(pos, after, 3);
			level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, after));
		}
		return InteractionResult.SUCCESS;
	}

	private static BlockState afterHarvest(final BlockState state) {
		if (!NEEDS.containsKey(state.getBlock())) {
			return null;
		}
		if (state.getBlock() instanceof CropBlock crop) {
			return crop.isMaxAge(state) ? Blocks.AIR.defaultBlockState() : null;
		}
		return state.is(Blocks.COCOA) && state.getValue(CocoaBlock.AGE) == CocoaBlock.MAX_AGE ? state.setValue(CocoaBlock.AGE, 0) : null;
	}
}
