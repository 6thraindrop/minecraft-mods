package bountifulcrops.irrigation;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.state.BlockState;

/** 서로 이어져 물을 나르는 블록. */
interface WaterPart {
	/** 이 면으로 다른 부품과 이어지는지. 막힌 밸브도 이어져는 있다. */
	boolean joins(BlockState state, Direction side);

	/** 받은 물을 다음 칸으로 넘기는지. */
	default boolean passesWater(final BlockState state) {
		return false;
	}

	static boolean joined(final BlockState neighbour, final Direction towardNeighbour) {
		return neighbour.getBlock() instanceof WaterPart part && part.joins(neighbour, towardNeighbour.getOpposite());
	}

	/** 부품을 들고 누르면 조작하지 않고 그 옆에 놓게 한다. */
	static boolean isPlacing(final Player player) {
		return player.getMainHandItem().getItem() instanceof BlockItem item && item.getBlock() instanceof WaterPart;
	}
}
