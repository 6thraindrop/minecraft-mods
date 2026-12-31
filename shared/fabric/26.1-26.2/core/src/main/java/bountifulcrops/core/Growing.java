package bountifulcrops.core;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** 모든 작물이 함께 쓰는 재배 규칙. */
public final class Growing {
	public static final TagKey<Block> GREENHOUSE_ROOF =
		TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(BountifulCore.ID, "greenhouse_roof"));
	/** 자리를 꽉 채우더라도 온실 지붕과 작물 사이에 있어도 되는 블록. 다른 모드가 채운다. */
	private static final TagKey<Block> ALLOWED_UNDER_ROOF =
		TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(BountifulCore.ID, "allowed_under_greenhouse_roof"));
	/** 온실은 기후나 계절이 작물을 막을 때만 쓸모가 있다. */
	static final boolean GREENHOUSE_IS_USEFUL = Climate.LIMITS_GROWTH || FabricLoader.getInstance().isModLoaded("farming_season");
	/** 온실 지붕을 찾는 높이. */
	private static final int ROOF_HEIGHT = 24;
	/** 온실 블록이 온실 지붕으로 만드는 유리의 옆 거리와 위아래 거리. */
	public static final int GREENHOUSE_RANGE = 4;
	public static final int GREENHOUSE_HEIGHT = 2;
	private static final int WITHER_CHANCE = 4;
	/** 이보다 얇은 양탄자나 다락문은 온실 지붕을 가리지 않는다. */
	private static final double THICK = 0.5;
	private static final Map<BlockState, Boolean> COVERS_SPACE = new ConcurrentHashMap<>();

	private Growing() {
	}

	/** 버섯은 기후와 제철에 더해 어두운 곳이어야 자란다. 바닐라 버섯과 같은 밝기다. */
	public static boolean isDarkEnough(final LevelReader level, final BlockPos pos) {
		return level.getRawBrightness(pos, 0) < 13;
	}

	/** 기후와 제철이 모두 맞거나 온실 지붕 아래에 있으면 자란다. */
	public static boolean canGrow(final LevelReader level, final BlockPos pos, final GrowingNeeds needs) {
		return Season.suits(level, pos, needs.seasons()) && suitsClimate(level, pos, needs) || isInGreenhouse(level, pos);
	}

	/** 기후가 맞지 않거나 겨울이나 건기를 나지 못하는 작물은 온실 밖에서 시든다. 다른 철과 얼지 않는 건조 기후의 겨울에는 멈추기만 한다. */
	static boolean canSurvive(final LevelReader level, final BlockPos pos, final GrowingNeeds needs) {
		return canSurviveOutside(level, pos, needs) || isInGreenhouse(level, pos);
	}

	/** 온실이 아니어도 시들지 않는지 본다. */
	static boolean canSurviveOutside(final LevelReader level, final BlockPos pos, final GrowingNeeds needs) {
		Season now = Season.at(level, pos);
		boolean harsh = now == Season.DRY || now == Season.WINTER && !Climate.DRY.matches(level.getBiome(pos));
		boolean tooHarsh = harsh && !now.suits(needs.seasons());
		return !tooHarsh && suitsClimate(level, pos, needs);
	}

	/** 이 작물을 여기에 심으면 시드는지 본다. */
	public static boolean wouldWither(final LevelReader level, final BlockPos pos, final BlockState crop) {
		return crop.getBlock() instanceof FieldCropBlock field ? !canSurvive(level, pos, field.needs) : VanillaCrops.wouldWither(level, pos, crop);
	}

	private static boolean suitsClimate(final LevelReader level, final BlockPos pos, final GrowingNeeds needs) {
		return !Climate.LIMITS_GROWTH || needs.climates().stream().anyMatch(climate -> climate.matches(level.getBiome(pos)));
	}

	/** 살 수 없는 곳의 작물이 이번 틱에 시드는지 본다. 하루 안에 거의 다 시든다. */
	static boolean withersNow(final RandomSource random) {
		return random.nextInt(WITHER_CHANCE) == 0;
	}

	/** 위에 온실 블록이나, 온실 블록 둘레의 유리 블록이 있는지 본다. */
	public static boolean isInGreenhouse(final LevelReader level, final BlockPos pos) {
		BlockPos.MutableBlockPos above = pos.mutable();
		for (int i = 0; i < ROOF_HEIGHT; i++) {
			BlockState state = level.getBlockState(above.move(0, 1, 0));
			if (state.is(BountifulCore.GREENHOUSE)) {
				return true;
			}
			if (state.is(GREENHOUSE_ROOF)) {
				return isNearGreenhouseBlock(level, above);
			}
			if (!letsRoofThrough(state)) {
				return false;
			}
		}
		return false;
	}

	private static boolean isNearGreenhouseBlock(final LevelReader level, final BlockPos glass) {
		BlockPos lowest = glass.offset(-GREENHOUSE_RANGE, -GREENHOUSE_HEIGHT, -GREENHOUSE_RANGE);
		BlockPos highest = glass.offset(GREENHOUSE_RANGE, GREENHOUSE_HEIGHT, GREENHOUSE_RANGE);
		for (BlockPos pos : BlockPos.betweenClosed(lowest, highest)) {
			if (level.getBlockState(pos).is(BountifulCore.GREENHOUSE)) {
				return true;
			}
		}
		return false;
	}

	private static boolean letsRoofThrough(final BlockState state) {
		return state.isAir()
			|| state.is(BlockTags.LEAVES)
			|| state.is(BlockTags.LOGS)
			|| state.is(ALLOWED_UNDER_ROOF)
			|| !COVERS_SPACE.computeIfAbsent(state, Growing::coversSpace);
	}

	/** 온전한 블록, 반 블록, 계단, 경작지처럼 위에서 볼 때 칸을 빈틈없이 덮는 두꺼운 블록인지 본다. */
	private static boolean coversSpace(final BlockState state) {
		VoxelShape shape = state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
		if (shape.isEmpty() || shape.max(Direction.Axis.Y) - shape.min(Direction.Axis.Y) < THICK) {
			return false;
		}
		VoxelShape shadow = Shapes.empty();
		for (AABB box : shape.toAabbs()) {
			shadow = Shapes.or(shadow, Shapes.box(box.minX, 0.0, box.minZ, box.maxX, 1.0, box.maxZ));
		}
		return !Shapes.joinIsNotEmpty(Shapes.block(), shadow, BooleanOp.ONLY_FIRST);
	}

	/** 수확물을 떨어뜨리고 블록을 수확 뒤 상태로 되돌린다. 수확물은 전리품 표 {@code harvest/<블록 id>}가 정한다. */
	static void harvest(final ServerLevel level, final BlockPos pos, final BlockState state, final BlockState after, final Entity harvester) {
		harvest(level, pos, state, after, harvester, null);
	}

	/**
	 * @param seed 떨어뜨리지 않고 하나 남겨 둘 씨앗. 없으면 {@code null}
	 * @return 씨앗을 남겼는지
	 */
	static boolean harvest(
		final ServerLevel level, final BlockPos pos, final BlockState state, final BlockState after, final Entity harvester, final @Nullable Item seed
	) {
		boolean[] kept = {false};
		Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		ResourceKey<LootTable> table = ResourceKey.create(Registries.LOOT_TABLE, id.withPrefix("harvest/"));
		Drops.drop(
			level, table, state, harvester, (dropLevel, stack) -> {
				if (seed != null && !kept[0] && stack.is(seed)) {
					stack.shrink(1);
					kept[0] = true;
				}
				Block.popResource(dropLevel, pos, stack);
			}
		);
		level.playSound(
			null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + level.getRandom().nextFloat() * 0.4F
		);
		level.setBlock(pos, after, 2);
		level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(harvester, after));
		return kept[0];
	}

	/** 26.2까지는 거두는 전리품을 뽑는 함수를 블록에서만 부를 수 있다. */
	private abstract static class Drops extends Block {
		private Drops(final BlockBehaviour.Properties properties) {
			super(properties);
		}

		static void drop(
			final ServerLevel level, final ResourceKey<LootTable> table, final BlockState state, final Entity harvester, final BiConsumer<ServerLevel, ItemStack> output
		) {
			Block.dropFromBlockInteractLootTable(level, table, state, null, null, harvester, output);
		}
	}
}
