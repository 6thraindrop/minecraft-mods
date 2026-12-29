package bountifulcrops.irrigation;

import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** 열려 있으면 펌프에서 받은 물로 논을 채우고, 닫혀 있으면 논의 물을 빼서 채울 때 쓴 만큼 탱크에 돌려준다. */
public class PaddyInletBlockEntity extends BlockEntity {
	/** 1초에 채우는 칸 수. */
	static final int CELLS_PER_SECOND = 4;
	/** 물 한 칸으로 채우는 논의 칸 수. 논물은 반 칸 높이다. */
	static final int CELLS_PER_WATER = 8 / PaddyWaterBlock.DEPTH;
	private long filledAt;
	/** 이번 1초 동안 더 채울 수 있는 칸 수. */
	private int quota;
	/** 펌프의 물로 채워 논에 남아 있는 칸 수. */
	private int filled;
	/** 물 한 칸을 받아 아직 다 붓지 않은 몫. 논의 칸 수로 센다. */
	private int spare;

	PaddyInletBlockEntity(final BlockPos pos, final BlockState state) {
		super(BountifulIrrigation.INLET_ENTITY, pos, state);
	}

	void tick(final ServerLevel level) {
		if (Math.floorMod(level.getGameTime() + this.worldPosition.hashCode(), PumpBlockEntity.INTERVAL) != 0) {
			return;
		}
		List<BlockPos> paddy = this.paddy(level);
		if (paddy == null) {
			return;
		}
		if (this.getBlockState().getValue(PaddyInletBlock.OPEN)) {
			Paddy.settle(level, paddy);
		} else {
			int drained = Paddy.drain(level, paddy);
			if (drained > 0) {
				this.returnWater(level, paddy, drained);
			}
		}
	}

	/**
	 * 펌프의 물로 채운 만큼을 파이프로 이어진 탱크에 돌려준다. 어느 급수구가 채웠든 이 논에 채운 것을 모두 친다.
	 * 저절로 흘러든 물은 돌려주지 않고, 담을 자리가 없으면 없어진다.
	 */
	private void returnWater(final ServerLevel level, final List<BlockPos> paddy, final int drained) {
		int cells = 0;
		for (BlockPos cell : paddy) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				if (level.getBlockEntity(cell.relative(side)) instanceof PaddyInletBlockEntity inlet && inlet.front().equals(cell)) {
					cells += inlet.filled;
					inlet.filled = 0;
					inlet.setChanged();
				}
			}
		}
		this.spare += Math.min(cells, drained);
		int water = this.spare / CELLS_PER_WATER;
		this.spare %= CELLS_PER_WATER;
		for (WaterTankBlockEntity tank : PumpBlockEntity.follow(level, this.worldPosition).tanks()) {
			water -= tank.add(level, water);
		}
	}

	/** 펌프가 물을 보냈다. 펌프 여러 대가 보내도 1초에 정한 칸까지만 채운다. source는 물 한 칸을 퍼 오고, 물이 없으면 false다. */
	void supply(final ServerLevel level, final BooleanSupplier source) {
		if (level.getGameTime() - this.filledAt >= PumpBlockEntity.INTERVAL) {
			this.filledAt = level.getGameTime();
			this.quota = CELLS_PER_SECOND;
		}
		List<BlockPos> paddy = this.quota > 0 && this.getBlockState().getValue(PaddyInletBlock.OPEN) ? this.paddy(level) : null;
		if (paddy == null) {
			return;
		}
		for (BlockPos cell : Paddy.empty(level, paddy, this.quota)) {
			if (this.spare == 0) {
				if (!source.getAsBoolean()) {
					return;
				}
				this.spare = CELLS_PER_WATER;
			}
			Paddy.flood(level, cell);
			this.spare--;
			this.filled++;
			this.quota--;
			this.setChanged();
		}
	}

	/** 앞쪽의 논. 채우거나 뺄 수 없는 곳이면 null. */
	@Nullable List<BlockPos> paddy(final ServerLevel level) {
		BlockPos front = this.front();
		return level.isLoaded(front) ? Paddy.find(level, front, Paddy.LARGEST) : null;
	}

	private BlockPos front() {
		return this.worldPosition.relative(this.getBlockState().getValue(PaddyInletBlock.FACING));
	}

	@Override
	protected void loadAdditional(final CompoundTag input, final HolderLookup.Provider registries) {
		super.loadAdditional(input, registries);
		this.filled = Math.max(0, BountifulIrrigation.readInt(input, "filled"));
		this.spare = Math.clamp(BountifulIrrigation.readInt(input, "spare"), 0, CELLS_PER_WATER);
	}

	@Override
	protected void saveAdditional(final CompoundTag output, final HolderLookup.Provider registries) {
		super.saveAdditional(output, registries);
		output.putInt("filled", this.filled);
		output.putInt("spare", this.spare);
	}
}
