package bountifulcrops.core;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** 통나무 옆면과 윗면, 또는 버섯 배지에 종균을 심어 키우는 버섯. 기후와 제철이 맞고 어두우면 자란다. 맞지 않아도 시들지 않고 멈추기만 한다. */
public class MushroomCropBlock extends BushBlock implements BonemealableBlock {
	public static final TagKey<Block> SUPPORTS_MUSHROOMS =
		TagKey.create(Registries.BLOCK, new ResourceLocation(BountifulCore.ID, "supports_mushrooms"));
	/** 통나무보다 버섯이 빨리 자라는 블록. */
	private static final TagKey<Block> SPEEDS_UP_MUSHROOMS =
		TagKey.create(Registries.BLOCK, new ResourceLocation(BountifulCore.ID, "speeds_up_mushrooms"));
	public static final int MAX_AGE = 3;
	public static final int AGE_AFTER_HARVEST = 1;
	public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
	/** 버섯이 붙어 있는 블록의 방향. */
	public static final EnumProperty<Direction> SUPPORT = EnumProperty.create("support", Direction.class, direction -> direction != Direction.UP);
	private static final float GROWTH_CHANCE = 6.0F;
	/** 배지에서 통나무보다 몇 배 빨리 자라는지. */
	private static final int SPEED_UP = 2;
	private final GrowingNeeds needs;
	private final float slowness;

	public MushroomCropBlock(final GrowingNeeds needs, final float slowness, final BlockBehaviour.Properties properties) {
		super(properties);
		this.needs = needs;
		this.slowness = slowness;
		this.registerDefaultState(this.stateDefinition.any().setValue(AGE, 0).setValue(SUPPORT, Direction.DOWN));
	}

	/** 1.20.3부터 모든 블록에 있어야 한다. */
	protected MapCodec<? extends BushBlock> method_53969() {
		return MapCodec.unit(this);
	}

	@Override
	public @Nullable BlockState getStateForPlacement(final BlockPlaceContext context) {
		Direction support = context.getClickedFace().getOpposite();
		return support == Direction.UP ? null : this.defaultBlockState().setValue(SUPPORT, support);
	}

	@Override
	public boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
		return level.getBlockState(pos.relative(state.getValue(SUPPORT))).is(SUPPORTS_MUSHROOMS);
	}

	@Override
	public boolean isRandomlyTicking(final BlockState state) {
		return state.getValue(AGE) < MAX_AGE;
	}

	@Override
	public void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (state.getValue(AGE) < MAX_AGE && Growing.isDarkEnough(level, pos) && Growing.canGrow(level, pos, this.needs) && random.nextInt((int)(GROWTH_CHANCE * this.slowness)) < speed(state, level, pos)) {
			level.setBlock(pos, state.cycle(AGE), 2);
		}
	}

	private static int speed(final BlockState state, final LevelReader level, final BlockPos pos) {
		return level.getBlockState(pos.relative(state.getValue(SUPPORT))).is(SPEEDS_UP_MUSHROOMS) ? SPEED_UP : 1;
	}

	@Override
	public InteractionResult use(
		final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand, final BlockHitResult hitResult
	) {
		if (state.getValue(AGE) < MAX_AGE) {
			return super.use(state, level, pos, player, hand, hitResult);
		}
		if (level instanceof ServerLevel serverLevel) {
			Growing.harvest(serverLevel, pos, state, state.setValue(AGE, AGE_AFTER_HARVEST), player);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean isValidBonemealTarget(final LevelReader level, final BlockPos pos, final BlockState state, final boolean onClient) {
		return this.method_9651(level, pos, state);
	}

	/** 1.20.2부터의 모양. */
	public boolean method_9651(final LevelReader level, final BlockPos pos, final BlockState state) {
		return state.getValue(AGE) < MAX_AGE && Growing.isDarkEnough(level, pos) && Growing.canGrow(level, pos, this.needs);
	}

	@Override
	public boolean isBonemealSuccess(final Level level, final RandomSource random, final BlockPos pos, final BlockState state) {
		return true;
	}

	@Override
	public void performBonemeal(final ServerLevel level, final RandomSource random, final BlockPos pos, final BlockState state) {
		level.setBlock(pos, state.cycle(AGE), 2);
	}

	@Override
	public VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return switch (state.getValue(SUPPORT)) {
			case NORTH -> Block.box(3.0, 3.0, 0.0, 13.0, 13.0, 8.0);
			case SOUTH -> Block.box(3.0, 3.0, 8.0, 13.0, 13.0, 16.0);
			case WEST -> Block.box(0.0, 3.0, 3.0, 8.0, 13.0, 13.0);
			case EAST -> Block.box(8.0, 3.0, 3.0, 16.0, 13.0, 13.0);
			default -> Block.box(3.0, 0.0, 3.0, 13.0, 10.0, 13.0);
		};
	}

	@Override
	public ItemStack getCloneItemStack(final BlockGetter level, final BlockPos pos, final BlockState state) {
		return this.method_9574(null, pos, state);
	}

	/** 뒤 버전의 모양. */
	public ItemStack method_9574(final @Nullable LevelReader level, final BlockPos pos, final BlockState state) {
		return new ItemStack(this);
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AGE, SUPPORT);
	}
}
