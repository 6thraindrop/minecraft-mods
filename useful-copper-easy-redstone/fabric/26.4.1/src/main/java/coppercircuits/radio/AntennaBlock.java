package coppercircuits.radio;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** 송신기 위에 쌓아 무선 거리를 늘린다. 이 클래스는 밀랍을 발라 녹슬지 않는 것이다. */
public class AntennaBlock extends Block {
	static final int MAX_STACK = 4;
	private static final VoxelShape SHAPE = Shapes.or(Block.box(7, 0, 7, 9, 16, 9), Block.box(2, 11, 7, 14, 13, 9), Block.box(7, 5, 3, 9, 7, 13));
	private final WeatherState age;

	public AntennaBlock(final WeatherState age, final BlockBehaviour.Properties properties) {
		super(properties);
		this.age = age;
	}

	public WeatherState getAge() {
		return this.age;
	}

	/** 늘려 주는 거리. */
	int gain() {
		return switch (this.age) {
			case UNAFFECTED -> 32;
			case EXPOSED -> 24;
			case WEATHERED -> 16;
			case OXIDIZED -> 8;
		};
	}

	/** 이 자리의 안테나를 받치는 송신기. 네 개를 넘거나 다른 것 위면 null이다. */
	static @Nullable BlockPos transmitterUnder(final LevelReader level, final BlockPos pos) {
		for (int i = 1; i <= MAX_STACK; i++) {
			Block block = level.getBlockState(pos.below(i)).getBlock();
			if (block instanceof TransmitterBlock) {
				return pos.below(i);
			}

			if (!(block instanceof AntennaBlock)) {
				return null;
			}
		}

		return null;
	}

	private static void tellTransmitter(final ServerLevel level, final BlockPos pos) {
		BlockPos transmitter = transmitterUnder(level, pos);
		if (transmitter != null && level.getBlockEntity(transmitter) instanceof TransmitterBlockEntity entity) {
			entity.evaluate(level);
		}
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
		return transmitterUnder(level, pos) != null;
	}

	@Override
	protected BlockState updateShape(
		final BlockState state, final LevelReader level, final ScheduledTickAccess ticks, final BlockPos pos,
		final Direction direction, final BlockPos neighbourPos, final BlockState neighbourState, final RandomSource random
	) {
		return direction == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
	}

	@Override
	protected void onPlace(final BlockState state, final Level level, final BlockPos pos, final BlockState oldState, final boolean movedByPiston) {
		if (level instanceof ServerLevel server) {
			tellTransmitter(server, pos);
		}
	}

	@Override
	protected void affectNeighborsAfterRemoval(final BlockState state, final ServerLevel level, final BlockPos pos, final boolean movedByPiston) {
		tellTransmitter(level, pos);
	}
}
