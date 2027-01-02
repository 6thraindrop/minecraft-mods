package slabs;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/** 시간이 지나면 녹스는 구리 조각들. 밀랍칠한 구리는 보통 블록을 쓴다. */
final class Copper {
	private Copper() {
	}

	static class Middle extends MiddleSlabBlock implements WeatheringCopper {
		private final WeatherState age;

		Middle(final WeatherState age, final Block slab, final BlockBehaviour.Properties properties) {
			super(slab, properties);
			this.age = age;
		}

		@Override
		protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
			this.changeOverTime(state, level, pos, random);
		}

		@Override
		protected boolean isRandomlyTicking(final BlockState state) {
			return this.age != WeatherState.OXIDIZED;
		}

		@Override
		public WeatherState getAge() {
			return this.age;
		}
	}

	static class Vertical extends VerticalSlabBlock implements WeatheringCopper {
		private final WeatherState age;

		Vertical(final WeatherState age, final BlockBehaviour.Properties properties) {
			super(properties);
			this.age = age;
		}

		@Override
		protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
			this.changeOverTime(state, level, pos, random);
		}

		@Override
		protected boolean isRandomlyTicking(final BlockState state) {
			return this.age != WeatherState.OXIDIZED;
		}

		@Override
		public WeatherState getAge() {
			return this.age;
		}
	}

	static class Mini extends MiniBlock implements WeatheringCopper {
		private final WeatherState age;

		Mini(final WeatherState age, final BlockBehaviour.Properties properties) {
			super(properties);
			this.age = age;
		}

		@Override
		protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
			this.changeOverTime(state, level, pos, random);
		}

		@Override
		protected boolean isRandomlyTicking(final BlockState state) {
			return this.age != WeatherState.OXIDIZED;
		}

		@Override
		public WeatherState getAge() {
			return this.age;
		}
	}
}
