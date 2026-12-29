package bountifulcrops.irrigation;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** 물을 뿌리는 블록. 재료가 범위와 자라는 속도를, 붙인 면이 모양(바닥형, 천장형, 벽형)을 정한다. */
public class SprinklerBlock extends BaseEntityBlock implements WaterPart {
	/** 물이 나오는 쪽. 반대쪽에 파이프가 이어진다. */
	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
	/** 지금 물이 나오는지. */
	public static final BooleanProperty SPRAYING = BooleanProperty.create("spraying");
	private static final Map<Direction, VoxelShape> SHAPES = Map.of(
		Direction.UP, Block.box(4.0, 0.0, 4.0, 12.0, 11.0, 12.0), Direction.DOWN, Block.box(4.0, 5.0, 4.0, 12.0, 16.0, 12.0),
		Direction.NORTH, Block.box(4.0, 4.0, 5.0, 12.0, 12.0, 16.0), Direction.SOUTH, Block.box(4.0, 4.0, 0.0, 12.0, 12.0, 11.0),
		Direction.WEST, Block.box(5.0, 4.0, 4.0, 16.0, 12.0, 12.0), Direction.EAST, Block.box(0.0, 4.0, 4.0, 11.0, 12.0, 12.0)
	);
	/** 물이 나오는 동안 화면에 보여 줄 것. 게임 화면이 있을 때만 {@link BountifulIrrigationClient}가 채운다. */
	static BlockEntityTicker<SprinklerBlockEntity> waterEffect = (level, pos, state, sprinkler) -> {
	};
	/** 가운데에서 끝까지의 칸 수. 2이면 5x5칸이다. */
	final int radius;
	/** 작물이 더 빨리 자라는 정도. 0.2이면 20% 빠르다. */
	final float extraGrowth;

	SprinklerBlock(final int radius, final float extraGrowth, final BlockBehaviour.Properties properties) {
		super(properties);
		this.radius = radius;
		this.extraGrowth = extraGrowth;
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP).setValue(SPRAYING, false));
	}

	/** 1.20.3부터 모든 블록에 있어야 하는 codec(). 1.20.1에는 없어서 게임 안의 이름으로 적는다. */
	protected MapCodec<SprinklerBlock> method_53969() {
		return MapCodec.unit(this);
	}

	@Override
	public boolean joins(final BlockState state, final Direction side) {
		return side == state.getValue(FACING).getOpposite();
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getClickedFace());
	}

	/** 이 버전까지는 블록 엔티티가 있는 블록을 따로 말하지 않으면 그리지 않는다. */
	@Override
	public RenderShape getRenderShape(final BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new SprinklerBlockEntity(pos, state);
	}

	@Override
	public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		if (level.isClientSide()) {
			return state.getValue(SPRAYING) ? createTickerHelper(type, BountifulIrrigation.SPRINKLER_ENTITY, waterEffect) : null;
		}
		return createTickerHelper(type, BountifulIrrigation.SPRINKLER_ENTITY, (world, pos, current, sprinkler) -> sprinkler.tick((ServerLevel)world));
	}

	@Override
	public VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPES.get(state.getValue(FACING));
	}

	@Override
	public boolean propagatesSkylightDown(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return true;
	}

	@Override
	public boolean isPathfindable(final BlockState state, final BlockGetter level, final BlockPos pos, final PathComputationType type) {
		return false;
	}

	@Override
	public BlockState rotate(final BlockState state, final Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	public BlockState mirror(final BlockState state, final Mirror mirror) {
		return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, SPRAYING);
	}
}
