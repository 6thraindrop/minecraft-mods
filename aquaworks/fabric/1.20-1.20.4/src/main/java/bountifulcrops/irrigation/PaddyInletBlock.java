package bountifulcrops.irrigation;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/** 둑에 끼워 앞쪽 논에 물을 채우고 빼는 급수구. 밸브처럼 손이나 레드스톤 신호로 바꾼다. */
public class PaddyInletBlock extends BaseEntityBlock implements WaterPart {
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	/** 열려 있으면 채우고, 닫혀 있으면 뺀다. */
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
	private static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	PaddyInletBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, true).setValue(POWERED, false));
	}

	/** 1.20.3부터 모든 블록에 있어야 하는 codec(). 1.20.1에는 없어서 게임 안의 이름으로 적는다. */
	protected MapCodec<PaddyInletBlock> method_53969() {
		return MapCodec.unit(this);
	}

	/** 물이 나오는 앞쪽만 빼고 이어진다. */
	@Override
	public boolean joins(final BlockState state, final Direction side) {
		return side != state.getValue(FACING);
	}

	/** 다른 블록의 옆면에 놓으면 그 반대쪽을, 윗면이나 아랫면에 놓으면 플레이어를 본다. */
	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		Direction clicked = context.getClickedFace();
		return this.defaultBlockState()
			.setValue(FACING, clicked.getAxis().isHorizontal() ? clicked : context.getHorizontalDirection().getOpposite())
			.setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
	}

	@Override
	public InteractionResult use(
		final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand, final BlockHitResult hit
	) {
		if (WaterPart.isPlacing(player)) {
			return InteractionResult.PASS;
		}
		if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof PaddyInletBlockEntity inlet) {
			boolean works = inlet.paddy(serverLevel) != null;
			this.turn(state.cycle(OPEN), level, pos, player);
			if (!works) {
				player.displayClientMessage(Component.translatable("message.aquaworks.not_a_paddy", Paddy.LARGEST), true);
			}
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void neighborChanged(
		final BlockState state, final Level level, final BlockPos pos, final Block block, final BlockPos neighbourPos, final boolean movedByPiston
	) {
		boolean signal = level.hasNeighborSignal(pos);
		if (level.isClientSide() || signal == state.getValue(POWERED)) {
			return;
		}
		BlockState changed = state.setValue(POWERED, signal);
		if (state.getValue(OPEN) == signal) {
			level.setBlock(pos, changed, 2);
		} else {
			this.turn(changed.setValue(OPEN, signal), level, pos, null);
		}
	}

	private void turn(final BlockState turned, final Level level, final BlockPos pos, final @Nullable Player player) {
		boolean open = turned.getValue(OPEN);
		level.setBlock(pos, turned, 2);
		level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.4F, open ? 0.6F : 0.5F);
		level.gameEvent(player, open ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
	}

	/** 이 버전까지는 블록 엔티티가 있는 블록을 따로 말하지 않으면 그리지 않는다. */
	@Override
	public RenderShape getRenderShape(final BlockState state) {
		return RenderShape.MODEL;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new PaddyInletBlockEntity(pos, state);
	}

	@Override
	public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide()
			? null
			: createTickerHelper(type, BountifulIrrigation.INLET_ENTITY, (world, pos, current, inlet) -> inlet.tick((ServerLevel)world));
	}

	@Override
	public BlockState rotate(final BlockState state, final Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	public BlockState mirror(final BlockState state, final Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, OPEN, POWERED);
	}
}
