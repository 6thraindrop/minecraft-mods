package slabs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** 미니. 한 칸에 여덟 개까지 들어간다. 몇 개인지는 블록 상태가, 어디 있는지는 {@link MiniBlockEntity}가 맡는다. */
public class MiniBlock extends PartBlock implements EntityBlock {
	public static final IntegerProperty COUNT = IntegerProperty.create("count", 1, 8);
	/** 조준이 이 블록 안의 빈자리를 가리키지 않는다. */
	private static final int NOWHERE = -1;

	public MiniBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.defaultBlockState().setValue(COUNT, 1));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(COUNT);
	}

	@Override
	protected boolean isWhole(final BlockState state) {
		return state.getValue(COUNT) == 8;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new MiniBlockEntity(pos, state);
	}

	/** 구리가 녹슬거나 밀랍을 입어 다른 블록이 되어도 조각의 자리는 남는다. */
	@Override
	public boolean shouldChangedStateKeepBlockEntity(final BlockState oldState) {
		return oldState.getBlock() instanceof MiniBlock;
	}

	static int pieces(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return level.getBlockEntity(pos) instanceof MiniBlockEntity entity ? entity.pieces() : Pieces.standard(state.getValue(COUNT));
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return this.isWhole(state) ? Shapes.block() : Pieces.shape(pieces(state, level, pos));
	}

	/** 조각의 자리는 블록 상태만으로는 알 수 없으므로, 가득 찼을 때만 옆 블록과 빛을 가린다. */
	@Override
	protected VoxelShape getOcclusionShape(final BlockState state) {
		return this.isWhole(state) ? Shapes.block() : Shapes.empty();
	}

	@Override
	public @Nullable BlockState getStateForPlacement(final BlockPlaceContext context) {
		int spot = this.spot(context);
		if (spot == NOWHERE) {
			return null;
		}

		BlockPos pos = context.getClickedPos();
		BlockState existing = context.getLevel().getBlockState(pos);
		if (!existing.is(this)) {
			return this.soaked(context);
		}

		if (!Pieces.fits(pieces(existing, context.getLevel(), pos), spot)) {
			return null;
		}

		BlockState grown = existing.setValue(COUNT, existing.getValue(COUNT) + 1);
		return this.isWhole(grown) ? grown.setValue(WATERLOGGED, false) : grown;
	}

	@Override
	protected boolean canBeReplaced(final BlockState state, final BlockPlaceContext context) {
		return !this.isWhole(state) && context.getItemInHand().is(this.asItem()) && this.spot(context) != NOWHERE;
	}

	/** 조준한 곳에 놓일 조각의 자리 번호. 누른 조각에 맞닿을 자리가 칸을 벗어나면 {@link #NOWHERE}. */
	int spot(final BlockPlaceContext context) {
		Direction face = context.getClickedFace();
		int[] spot = new int[3];
		for (Axis axis : Axis.VALUES) {
			spot[axis.ordinal()] = Aim.third(context, axis);
		}

		int along = face.getAxis().ordinal();
		if (!context.replacingClickedOnBlock()) {
			spot[along] = Aim.against(face);
		} else if (Aim.clicked(context).is(this)) {
			int edge = (int) Math.round(Aim.within(context, face.getAxis()) * 4);
			spot[along] = face.getAxisDirection() == AxisDirection.POSITIVE ? edge : edge - 2;
			if (spot[along] < Aim.LOW || spot[along] > Aim.HIGH) {
				return NOWHERE;
			}
		} else if (face.getAxis() == Axis.Y) {
			spot[along] = Aim.against(face);
		}

		return Pieces.index(spot[0], spot[1], spot[2]);
	}
}
