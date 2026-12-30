package bountifulcrops.cooking;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

/** 화면을 열어 재료를 넣는 도구: 절구, 냄비, 찜기, 오븐, 음료대, 발효통, 기름틀, 튀김기. */
public class MachineBlock extends KitchenBlock {
	MachineBlock(final Tool tool, final double width, final double height, final BlockBehaviour.Properties properties) {
		super(tool, width, height, properties);
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new MachineBlockEntity(pos, state);
	}

	@Override
	public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return level.isClientSide()
			? null
			: createTickerHelper(type, BountifulCooking.MACHINE_ENTITY, (world, pos, current, machine) -> machine.tick((ServerLevel)world));
	}

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
			player.openMenu(machine);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected boolean hasAnalogOutputSignal(final BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(final BlockState state, final Level level, final BlockPos pos, final Direction direction) {
		return this.method_9572(state, level, pos);
	}

	/** 1.21.8까지의 모양. */
	protected int method_9572(final BlockState state, final Level level, final BlockPos pos) {
		return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
	}

	@Override
	protected void affectNeighborsAfterRemoval(final BlockState state, final ServerLevel level, final BlockPos pos, final boolean movedByPiston) {
		Containers.updateNeighboursAfterDestroy(state, level, pos);
	}

	@Override
	public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource random) {
		if (!state.getValue(LIT)) {
			return;
		}
		double x = pos.getX() + 0.3 + random.nextDouble() * 0.4;
		double z = pos.getZ() + 0.3 + random.nextDouble() * 0.4;
		switch (this.tool()) {
			case COOKING_POT, STEAMER -> {
				level.addParticle(ParticleTypes.CLOUD, x, pos.getY() + 0.8, z, 0.0, 0.03, 0.0);
				if (random.nextInt(10) == 0) {
					level.playLocalSound(x, pos.getY() + 0.5, z, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.4F, 0.8F, false);
				}
			}
			case FRYER -> {
				level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 0.7, z, 0.0, 0.03, 0.0);
				level.addParticle(ParticleTypes.BUBBLE_POP, x, pos.getY() + 0.56, z, 0.0, 0.01, 0.0);
				if (random.nextInt(6) == 0) {
					level.playLocalSound(x, pos.getY() + 0.5, z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.7F, 1.7F, false);
				}
			}
			case OVEN -> {
				level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 1.05, z, 0.0, 0.02, 0.0);
				if (random.nextInt(10) == 0) {
					level.playLocalSound(x, pos.getY() + 0.5, z, SoundEvents.CAMPFIRE_CRACKLE, SoundSource.BLOCKS, 0.8F, 1.0F, false);
				}
			}
			default -> {
			}
		}
	}
}
