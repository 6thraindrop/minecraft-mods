package coppercircuits.radio;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 바닐라 구리와 같은 속도로 녹스는 안테나. */
public class WeatheringAntennaBlock extends AntennaBlock implements WeatheringCopper {
	public WeatheringAntennaBlock(final WeatherState age, final BlockBehaviour.Properties properties) {
		super(age, properties);
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		this.changeOverTime(state, level, pos, random);
	}

	@Override
	protected boolean isRandomlyTicking(final BlockState state) {
		return WeatheringCopper.getNext(state.getBlock()).isPresent();
	}
}
