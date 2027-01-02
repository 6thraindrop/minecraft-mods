package slabs;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 칸의 가운데 높이에 뜬 가로 반블록. 아이템은 바닐라 반블록을 그대로 쓴다. */
public class MiddleSlabBlock extends PartBlock {
	private static final VoxelShape SHAPE = Block.column(16, 4, 12);
	private final Block slab;

	public MiddleSlabBlock(final Block slab, final BlockBehaviour.Properties properties) {
		super(properties);
		this.slab = slab;
	}

	@Override
	public Item asItem() {
		return this.slab.asItem();
	}

	@Override
	protected boolean isWhole(final BlockState state) {
		return false;
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}
}
