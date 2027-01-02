package slabs;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** 조준한 자리에 미니 조각 하나를 놓는다. */
public class MiniItem extends BlockItem {
	private final MiniBlock block;

	public MiniItem(final MiniBlock block, final Item.Properties properties) {
		super(block, properties);
		this.block = block;
	}

	/** 칸 전체가 아니라 새로 놓을 조각 자리에만 아무도 없으면 된다. */
	@Override
	protected boolean canPlace(final BlockPlaceContext context, final BlockState stateForPlacement) {
		return context.getLevel().isUnobstructed(null, Pieces.piece(this.block.spot(context)).move(context.getClickedPos()));
	}

	@Override
	protected boolean placeBlock(final BlockPlaceContext context, final BlockState placementState) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState existing = level.getBlockState(pos);
		int pieces = existing.is(this.block) ? MiniBlock.pieces(existing, level, pos) : 0;
		pieces |= 1 << this.block.spot(context);
		if (!super.placeBlock(context, placementState)) {
			return false;
		}

		if (level.getBlockEntity(pos) instanceof MiniBlockEntity entity) {
			entity.setPieces(pieces);
		}

		return true;
	}
}
