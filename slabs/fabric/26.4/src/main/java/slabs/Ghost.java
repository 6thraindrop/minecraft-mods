package slabs;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import slabs.mixin.BlockItemInvoker;

/** 지금 놓으면 새로 생길 부분. 실제로 놓을 때와 같은 길로 계산하므로 놓이는 자리와 어긋나지 않는다. */
public record Ghost(BlockPos pos, VoxelShape shape) {
	/** 이 모드가 놓는 법을 정하는 아이템인지. */
	public static boolean knows(final ItemStack stack) {
		return stack.getItem() instanceof BlockItem item && knows(item.getBlock());
	}

	private static boolean knows(final Block block) {
		return block instanceof VerticalSlabBlock || block instanceof MiniBlock || Slabs.middle(block) != null;
	}

	/** 놓을 수 없으면 없다. */
	public static @Nullable Ghost of(final Player player, final InteractionHand hand, final BlockHitResult hit) {
		ItemStack stack = player.getItemInHand(hand);
		if (!knows(stack)) {
			return null;
		}

		BlockPlaceContext context = new BlockPlaceContext(player, hand, stack, hit);
		BlockState state = context.canPlace() ? ((BlockItemInvoker) stack.getItem()).slabs$getPlacementState(context) : null;
		if (state == null) {
			return null;
		}

		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos().immutable();
		if (state.getBlock() instanceof MiniBlock mini) {
			return new Ghost(pos, Pieces.piece(mini.spot(context)));
		}

		VoxelShape shape = state.getShape(level, pos, CollisionContext.empty());
		BlockState existing = level.getBlockState(pos);
		if (existing.is(state.getBlock())) {
			// 합쳐질 때는 더해지는 절반만
			shape = Shapes.join(shape, existing.getShape(level, pos, CollisionContext.empty()), BooleanOp.ONLY_FIRST);
		}

		return new Ghost(pos, shape);
	}
}
