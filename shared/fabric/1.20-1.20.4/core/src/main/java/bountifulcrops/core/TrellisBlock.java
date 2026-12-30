package bountifulcrops.core;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 덩굴 작물을 심는 지지대. 2개를 쌓아야 덩굴이 끝까지 자란다. */
public class TrellisBlock extends BushBlock {
	private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);

	public TrellisBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	/** 1.20.3부터 모든 블록에 있어야 한다. */
	protected MapCodec<? extends BushBlock> method_53969() {
		return MapCodec.unit(this);
	}

	@Override
	protected boolean mayPlaceOn(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return state.is(Blocks.FARMLAND)
			|| state.is(this)
			|| state.getBlock() instanceof TrellisCropBlock
			|| state.isFaceSturdy(level, pos, Direction.UP);
	}

	/** 밭 위에 있는 지지대는 덩굴 씨앗을 들고 누르면 덩굴로 바뀐다. */
	@Override
	public boolean canBeReplaced(final BlockState state, final BlockPlaceContext context) {
		return context.getItemInHand().getItem() instanceof BlockItem item
			&& item.getBlock() instanceof TrellisCropBlock
			&& context.getLevel().getBlockState(context.getClickedPos().below()).is(Blocks.FARMLAND);
	}

	@Override
	public VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}
}
