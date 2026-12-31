package bountifulfishing;

import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 날치가 알을 붙이는 짚단. 날치가 사는 바다의 수면에 띄워 두면 알이 붙는다. 봄과 여름이 제철이다. */
class SpawningStrawBlock extends GatheringBlock {
	private static final Habitat FLYING_FISH = new Habitat(List.of(Terrain.WARM_OCEAN), Set.of("spring", "summer"));
	private static final VoxelShape SHAPE = Block.box(1, 9, 1, 15, 16, 15);

	SpawningStrawBlock(final BlockBehaviour.Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape shape(final BlockState state) {
		return SHAPE;
	}

	/** 해초와 달리 다른 바다에서는 알이 전혀 붙지 않는다. */
	@Override
	protected float chance(final ServerLevel level, final BlockPos pos) {
		return FLYING_FISH.fits(level.getBiome(pos)) && isSurface(level, pos) ? FLYING_FISH.growthChance(level, pos) : 0;
	}

	@Override
	protected ItemStack gather(final ServerLevel level, final BlockPos pos, final RandomSource random) {
		return new ItemStack(NetContent.FLYING_FISH_ROE, random.nextIntBetweenInclusive(1, 2));
	}
}
