package slabs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 세운 반블록. 축의 앞쪽 끝, 중앙, 뒤쪽 끝에 서고, 양 끝이 차면 한 칸이 된다. */
public class VerticalSlabBlock extends PartBlock {
	/** 반블록이 바라보는 방향의 축. */
	public static final EnumProperty<Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	public static final EnumProperty<Place> PLACE = EnumProperty.create("place", Place.class);

	public VerticalSlabBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.defaultBlockState().setValue(AXIS, Axis.Z).setValue(PLACE, Place.LOW));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(AXIS, PLACE);
	}

	@Override
	protected boolean isWhole(final BlockState state) {
		return state.getValue(PLACE) == Place.DOUBLE;
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		Place place = state.getValue(PLACE);
		return state.getValue(AXIS) == Axis.X ? place.alongX : place.alongZ;
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		BlockState existing = context.getLevel().getBlockState(context.getClickedPos());
		if (existing.is(this)) {
			return existing.setValue(PLACE, Place.DOUBLE).setValue(WATERLOGGED, false);
		}

		BlockState result = this.soaked(context);
		Direction face = context.getClickedFace();
		if (!context.replacingClickedOnBlock()) {
			// 세로 반블록의 옆이나 위아래를 누르면 벽을 그대로 잇는다
			BlockState clicked = Aim.clicked(context);
			if (clicked.getBlock() instanceof VerticalSlabBlock slab && !slab.isWhole(clicked) && clicked.getValue(AXIS) != face.getAxis()) {
				return result.setValue(AXIS, clicked.getValue(AXIS)).setValue(PLACE, clicked.getValue(PLACE));
			}

			if (face.getAxis().isHorizontal()) {
				if (!context.isSecondaryUseActive()) {
					return result.setValue(AXIS, face.getAxis()).setValue(PLACE, Place.of(Aim.against(face)));
				}

				Axis across = face.getClockWise().getAxis();
				return result.setValue(AXIS, across).setValue(PLACE, Place.of(Aim.third(context, across)));
			}
		}

		Axis ahead = context.getHorizontalDirection().getAxis();
		return result.setValue(AXIS, ahead).setValue(PLACE, Place.of(Aim.third(context, ahead)));
	}

	@Override
	protected boolean canBeReplaced(final BlockState state, final BlockPlaceContext context) {
		Place place = state.getValue(PLACE);
		if (place == Place.DOUBLE || place == Place.MIDDLE || !context.getItemInHand().is(this.asItem())) {
			return false;
		}

		// 누른 칸이면 빈 쪽을 보는 면을 눌렀을 때만 채운다
		Direction face = context.getClickedFace();
		return !context.replacingClickedOnBlock() || face.getAxis() == state.getValue(AXIS) && Place.of(Aim.against(face)) == place;
	}

	@Override
	protected BlockState rotate(final BlockState state, final Rotation rotation) {
		return turn(state, rotation.rotate(front(state)));
	}

	@Override
	protected BlockState mirror(final BlockState state, final Mirror mirror) {
		return turn(state, mirror.mirror(front(state)));
	}

	/** 뒤쪽 끝이면 양의 방향, 나머지는 음의 방향으로 본다. */
	private static Direction front(final BlockState state) {
		return Direction.fromAxisAndDirection(state.getValue(AXIS), state.getValue(PLACE) == Place.HIGH ? AxisDirection.POSITIVE : AxisDirection.NEGATIVE);
	}

	private static BlockState turn(final BlockState state, final Direction front) {
		Place place = state.getValue(PLACE);
		if (place == Place.LOW || place == Place.HIGH) {
			place = front.getAxisDirection() == AxisDirection.POSITIVE ? Place.HIGH : Place.LOW;
		}

		return state.setValue(AXIS, front.getAxis()).setValue(PLACE, place);
	}

	public enum Place implements StringRepresentable {
		LOW("low", 0, 8),
		MIDDLE("middle", 4, 12),
		HIGH("high", 8, 16),
		DOUBLE("double", 0, 16);

		private final String name;
		private final VoxelShape alongX;
		private final VoxelShape alongZ;

		Place(final String name, final double from, final double to) {
			this.name = name;
			this.alongX = from == 0 && to == 16 ? Shapes.block() : Block.box(from, 0, 0, to, 16, 16);
			this.alongZ = from == 0 && to == 16 ? Shapes.block() : Block.box(0, 0, from, 16, 16, to);
		}

		static Place of(final int spot) {
			return values()[spot];
		}

		@Override
		public String getSerializedName() {
			return this.name;
		}
	}
}
