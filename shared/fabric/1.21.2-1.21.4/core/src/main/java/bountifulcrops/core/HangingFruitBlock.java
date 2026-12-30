package bountifulcrops.core;

import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** {@link FruitLeavesBlock} 아래에 매달려 꽃, 풋과일, 익은 과일 순서로 자라는 열매. 물이 흘러 들거나 잎이 없어지면 떨어진다. */
public class HangingFruitBlock extends Block {
	public static final int RIPE = BlockStateProperties.MAX_AGE_2;
	public static final IntegerProperty AGE = BlockStateProperties.AGE_2;
	private static final int GROWTH_CHANCE = 5;
	private static final VoxelShape SHAPE = Block.box(2.0, 2.0, 2.0, 14.0, 16.0, 14.0);
	private final GrowingNeeds needs;
	private final Supplier<Item> item;

	public HangingFruitBlock(final GrowingNeeds needs, final Supplier<Item> item, final BlockBehaviour.Properties properties) {
		super(properties);
		this.needs = needs;
		this.item = item;
		this.registerDefaultState(this.stateDefinition.any().setValue(AGE, 0));
	}

	/** 이 열매가 {@code leaf} 아래에서 이번 틱에 한 단계 자라는지 본다. */
	boolean growsNow(final ServerLevel level, final BlockPos leaf, final RandomSource random) {
		return random.nextInt(GROWTH_CHANCE) == 0
			&& Growing.canGrow(level, leaf, this.needs)
			&& level.getBlockState(leaf).getBlock() instanceof FruitLeavesBlock leaves
			&& leaves.isConnectedToLog(level, leaf);
	}

	@Override
	protected boolean isRandomlyTicking(final BlockState state) {
		return state.getValue(AGE) < RIPE;
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (state.getValue(AGE) < RIPE && this.growsNow(level, pos.above(), random)) {
			level.setBlock(pos, state.cycle(AGE), 2);
		}
	}

	@Override
	protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
		return level.getBlockState(pos.above()).getBlock() instanceof FruitLeavesBlock leaves && leaves.fruit() == this;
	}

	@Override
	protected BlockState updateShape(
		final BlockState state,
		final LevelReader level,
		final ScheduledTickAccess ticks,
		final BlockPos pos,
		final Direction directionToNeighbour,
		final BlockPos neighbourPos,
		final BlockState neighbourState,
		final RandomSource random
	) {
		return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
	}

	@Override
	protected InteractionResult useWithoutItem(
		final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hitResult
	) {
		if (state.getValue(AGE) < RIPE) {
			return super.useWithoutItem(state, level, pos, player, hitResult);
		}
		if (level instanceof ServerLevel serverLevel) {
			Growing.harvest(serverLevel, pos, state, Blocks.AIR.defaultBlockState(), player);
		}
		return InteractionResult.SUCCESS;
	}

	public ItemStack method_9574(final LevelReader level, final BlockPos pos, final BlockState state) {
		return this.getCloneItemStack(level, pos, state, false);
	}

	@Override
	protected ItemStack getCloneItemStack(final LevelReader level, final BlockPos pos, final BlockState state, final boolean includeData) {
		return new ItemStack(this.item.get());
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AGE);
	}
}
