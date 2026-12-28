package coppercircuits.radio;

import coppercircuits.device.GateLink;
import coppercircuits.device.Linking;
import coppercircuits.device.WireDevice;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** 송신기와 수신기가 함께 쓰는 동작. 앞뒤가 없어 어느 면에나 전선을 이을 수 있다. */
public abstract class RadioBlock extends Block implements WireDevice, EntityBlock {
	public static final int MAX_CHANNEL = 255;
	/** 겉면에 보이는 채널 번호. */
	public static final IntegerProperty CHANNEL = IntegerProperty.create("channel", 0, MAX_CHANNEL);
	static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	RadioBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(CHANNEL, 0).setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(CHANNEL, POWERED);
	}

	@Override
	public boolean acceptsWire(final BlockState state, final Direction side, final Direction face) {
		return face != side;
	}

	@Override
	protected void onPlace(final BlockState state, final Level level, final BlockPos pos, final BlockState oldState, final boolean movedByPiston) {
		// 막 놓은 기기는 다음 틱에 스스로 계산한다
		if (oldState.is(this) && !oldState.getValue(CHANNEL).equals(state.getValue(CHANNEL)) && level instanceof ServerLevel server) {
			this.channelChanged(server, pos, state);
		}
	}

	void channelChanged(final ServerLevel level, final BlockPos pos, final BlockState state) {
		this.wireChanged(level, pos, state);
	}

	@Override
	protected void neighborChanged(
		final BlockState state, final Level level, final BlockPos pos, final Block block, final @Nullable Orientation orientation, final boolean movedByPiston
	) {
		if (level instanceof ServerLevel server) {
			this.wireChanged(server, pos, state);
		}
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		return Linking.use(state, level, pos, player, () -> {
			if (player instanceof ServerPlayer serverPlayer) {
				RadioSettings.open(serverPlayer, (ServerLevel)level, pos, state);
			}
		});
	}

	static void setPowered(final ServerLevel level, final BlockPos pos, final boolean on) {
		BlockState state = level.getBlockState(pos);
		if (state.getValue(POWERED) != on) {
			level.setBlock(pos, state.setValue(POWERED, on), Block.UPDATE_CLIENTS);
		}
	}
}
