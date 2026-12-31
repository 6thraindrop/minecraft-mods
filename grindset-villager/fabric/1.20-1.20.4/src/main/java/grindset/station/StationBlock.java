package grindset.station;

import grindset.EntityHomeBlock;
import grindset.registry.CardItem;
import grindset.registry.RegistryBook;
import grindset.registry.VillagerHome;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** 경계소, 식량창고, 보금자리 블록. 우클릭하면 주민 수와 상태가 나온다. 경계소 말고는 상자처럼 열린다. */
public class StationBlock extends EntityHomeBlock implements VillagerHome {
	private static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	public final Station station;

	StationBlock(final Station station, final BlockBehaviour.Properties properties) {
		super(properties);
		this.station = station;
		this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public BlockState getStateForPlacement(final BlockPlaceContext context) {
		return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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
	public boolean accepts(final Villager villager) {
		return this.station.accepts(villager);
	}

	@Override
	public int limit() {
		return this.station.limit;
	}

	@Override
	public int roam() {
		return this.station.roam();
	}

	/** 농부는 자기 퇴비통에서 일하므로 직접 거래할 물건도 다시 채운다. */
	@Override
	public boolean restocks() {
		return this.station == Station.GRANARY;
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return StationContent.BLOCK_ENTITIES.get(this.station).create(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide() ? null : (world, pos, current, entity) -> ((Working)entity).tick((ServerLevel)world);
	}

	@Override
	public InteractionResult use(final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand, final BlockHitResult hit) {
		InteractionResult result = this.useItemOn(player.getItemInHand(hand), state, level, pos, player, hand, hit);
		if (result != null) {
			return result;
		}
		return hand == InteractionHand.MAIN_HAND ? this.useWithoutItem(state, level, pos, player, hit) : InteractionResult.PASS;
	}

	/** 손에 든 것으로 눌렀을 때. 빈손으로 누른 것으로 볼 때는 null이다. */
	private @Nullable InteractionResult useItemOn(
		final ItemStack stack, final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand, final BlockHitResult hit
	) {
		if (CardItem.link(stack, level, pos, player, this.getName())) {
			return InteractionResult.SUCCESS;
		}

		return null;
	}

	private InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof Working entity) {
			if (entity instanceof StationBlockEntity storage) {
				player.openMenu(storage);
			} else {
				player.displayClientMessage(this.title(server, pos, this.getName(), entity.status(server)), true);
			}
		}

		return InteractionResult.SUCCESS;
	}

	/** 이름, 등록한 주민 수, 상태. */
	Component title(final ServerLevel level, final BlockPos pos, final Component name, final StationBlockEntity.Status status) {
		int members = RegistryBook.get(level.getServer()).members(GlobalPos.of(level.dimension(), pos)).size();
		// 등록은 충분한데 아직 자리를 잡지 못했거나 도망간 때
		boolean waiting = status == StationBlockEntity.Status.NEEDS_VILLAGERS && members >= this.station.needed();
		return Component.translatable(
			"gui.grindset_villager.station.title", name, members, this.station.limit, (waiting ? StationBlockEntity.Status.WAITING : status).text()
		);
	}

	@Override
	public boolean hasAnalogOutputSignal(final BlockState state) {
		return this.station != Station.GUARD_POST;
	}

	@Override
	protected int signal(final Level level, final BlockPos pos) {
		return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
	}

	@Override
	protected void onGone(final ServerLevel level, final BlockPos pos) {
		RegistryBook.get(level.getServer()).removeAll(GlobalPos.of(level.dimension(), pos));
	}
}
