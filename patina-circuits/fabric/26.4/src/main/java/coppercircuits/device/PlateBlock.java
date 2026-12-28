package coppercircuits.device;

import coppercircuits.wire.WireNetwork;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** 바닥, 벽, 천장에 붙는 납작한 기기. */
abstract class PlateBlock extends Block implements WireDevice {
	/** 붙은 면. */
	static final EnumProperty<Direction> SUPPORT = EnumProperty.create("support", Direction.class);
	/** 놓을 때 바라본 쪽. 붙은 면과 나란하다. */
	static final EnumProperty<Direction> FRONT = EnumProperty.create("front", Direction.class);
	static final BooleanProperty POWERED = BlockStateProperties.POWERED;
	private static final Map<Direction, VoxelShape> SHAPES = Arrays.stream(Direction.values()).collect(Collectors.toMap(Function.identity(), PlateBlock::plate));

	PlateBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	private static VoxelShape plate(final Direction support) {
		return switch (support) {
			case DOWN -> Block.box(0, 0, 0, 16, 2, 16);
			case UP -> Block.box(0, 14, 0, 16, 16, 16);
			case NORTH -> Block.box(0, 0, 0, 16, 16, 2);
			case SOUTH -> Block.box(0, 0, 14, 16, 16, 16);
			case WEST -> Block.box(0, 0, 0, 2, 16, 16);
			case EAST -> Block.box(14, 0, 0, 16, 16, 16);
		};
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(SUPPORT, FRONT, POWERED);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPES.get(state.getValue(SUPPORT));
	}

	@Override
	public @Nullable BlockState getStateForPlacement(final BlockPlaceContext context) {
		Direction support = context.replacingClickedOnBlock() ? Direction.DOWN : context.getClickedFace().getOpposite();
		Direction front = Arrays.stream(context.getNearestLookingDirections()).filter(direction -> direction.getAxis() != support.getAxis()).findFirst().orElseThrow();
		return this.defaultBlockState().setValue(SUPPORT, support).setValue(FRONT, front);
	}

	@Override
	protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
		return MultifaceBlock.canAttachTo(level, pos, state.getValue(SUPPORT));
	}

	@Override
	protected BlockState updateShape(
		final BlockState state, final LevelReader level, final ScheduledTickAccess ticks, final BlockPos pos,
		final Direction direction, final BlockPos neighbourPos, final BlockState neighbourState, final RandomSource random
	) {
		return direction == state.getValue(SUPPORT) && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
	}

	@Override
	protected BlockState rotate(final BlockState state, final Rotation rotation) {
		return state.setValue(SUPPORT, rotation.rotate(state.getValue(SUPPORT))).setValue(FRONT, rotation.rotate(state.getValue(FRONT)));
	}

	@Override
	protected BlockState mirror(final BlockState state, final Mirror mirror) {
		return state.setValue(SUPPORT, mirror.mirror(state.getValue(SUPPORT))).setValue(FRONT, mirror.mirror(state.getValue(FRONT)));
	}

	@Override
	protected void neighborChanged(
		final BlockState state, final Level level, final BlockPos pos, final Block block, final @Nullable Orientation orientation, final boolean movedByPiston
	) {
		if (level instanceof ServerLevel server) {
			this.wireChanged(server, pos, state);
		}
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		return Linking.use(state, level, pos, player, () -> this.configure((ServerLevel)level, pos, state, player));
	}

	/** 웅크리고 우클릭했을 때. */
	void configure(final ServerLevel level, final BlockPos pos, final BlockState state, final Player player) {
	}

	/** 그쪽에 전선을 이었는지. */
	static boolean hasWire(final Level level, final BlockPos pos, final Direction side) {
		return WireNetwork.linksInto(level, pos).keySet().stream().anyMatch(link -> link.side() == side);
	}

	/** 그쪽에 이은 전선의 세기. */
	static int wireStrength(final BlockGetter level, final BlockPos pos, final BlockState state, final Direction side) {
		return WireNetwork.strengthInto(level, pos, side, state.getValue(SUPPORT));
	}

	static void updateWire(final ServerLevel level, final BlockPos pos, final BlockState state, final Direction side) {
		WireNetwork.deviceChanged(level, pos, side, state.getValue(SUPPORT));
	}
}
