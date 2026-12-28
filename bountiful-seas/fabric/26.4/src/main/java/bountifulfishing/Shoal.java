package bountifulfishing;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;

/** 떼로 다녀서 뜰채와 그물로 한꺼번에 잡는 것. */
public final class Shoal {
	/** 가운데 둔 5x5x3칸에 있어야 하는 물의 수. 물에 잠긴 통발과 그물의 칸도 센다. */
	public static final int WATER_NEEDED = 30;

	private Shoal() {
	}

	private static List<Fish> at(final ServerLevel level, final BlockPos pos) {
		return Terrain.at(level, pos).map(terrain -> Fish.ALL.stream().filter(fish -> fish.shoals() && fish.terrains().contains(terrain)).toList()).orElse(List.of());
	}

	/** 물이 넉넉하고 떼로 다니는 것이 사는지. */
	static boolean livesAt(final ServerLevel level, final BlockPos pos) {
		return hasEnoughWater(level, pos) && !at(level, pos).isEmpty();
	}

	/** 한 종류를 {@code least}~{@code most}마리 잡는다. 여기 사는 것이 없으면 빈손이다. */
	static ItemStack haul(final ServerLevel level, final BlockPos pos, final int least, final int most) {
		List<Fish> locals = at(level, pos);
		return locals.isEmpty() ? ItemStack.EMPTY : new ItemStack(Fish.pick(locals, level.getRandom()).item(), level.getRandom().nextIntBetweenInclusive(least, most));
	}

	static boolean hasEnoughWater(final ServerLevel level, final BlockPos center) {
		int water = 0;
		for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 1, 2))) {
			if (level.getFluidState(pos).is(FluidTags.WATER) && ++water >= WATER_NEEDED) {
				return true;
			}
		}
		return false;
	}
}
