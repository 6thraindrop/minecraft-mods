package bountifulcrops.cooking;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 요리 도구 블록이 함께 쓰는 것: 놓는 방향, 모양, 요리하는 중인지. */
abstract class KitchenBlock extends SpillingBlock {
	static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	/** 오븐은 불이 켜져 있는지, 나머지는 요리하는 중인지. */
	static final BooleanProperty LIT = BlockStateProperties.LIT;
	private final Tool tool;
	private final VoxelShape shape;

	KitchenBlock(final Tool tool, final double width, final double height, final BlockBehaviour.Properties properties) {
		super(properties);
		this.tool = tool;
		this.shape = Block.box(8.0 - width / 2, 0.0, 8.0 - width / 2, 8.0 + width / 2, height, 8.0 + width / 2);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
	}

	public Tool tool() {
		return this.tool;
	}

	/** 1.20.3부터 모든 블록에 있어야 한다. */
	protected MapCodec<KitchenBlock> method_53969() {
		return MapCodec.unit(this);
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, LIT);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	public VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return this.shape;
	}

	@Override
	public BlockState rotate(final BlockState state, final Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	public BlockState mirror(final BlockState state, final Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}
}
