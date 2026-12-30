package bountifulcrops.core;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/** 기후가 맞고 겨울이 아닐 때만 자라는 과일나무 묘목. */
public class ClimateSaplingBlock extends SaplingBlock {
	private final GrowingNeeds needs;

	public ClimateSaplingBlock(final GrowingNeeds needs, final ResourceKey<ConfiguredFeature<?, ?>> tree, final BlockBehaviour.Properties properties) {
		super(new TreeGrower(tree.identifier().toString(), Optional.empty(), Optional.of(tree), Optional.empty()), properties);
		this.needs = needs;
	}

	@Override
	protected boolean mayPlaceOn(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return super.mayPlaceOn(state, level, pos) || this.needs.climates().stream().anyMatch(climate -> climate.growsOnSand(state));
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		if (Growing.canGrow(level, pos, this.needs)) {
			super.randomTick(state, level, pos, random);
		}
	}

	@Override
	public boolean isValidBonemealTarget(final LevelReader level, final BlockPos pos, final BlockState state) {
		return Growing.canGrow(level, pos, this.needs) && super.isValidBonemealTarget(level, pos, state);
	}
}
