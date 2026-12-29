package bountifulcrops.irrigation;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** 물을 칸 수로 담는다. 서로 닿은 탱크는 물을 나누어, 아래층부터 고르게 찬다. */
public class WaterTankBlockEntity extends BlockEntity {
	/** 한 대에 담는 물. 펌프 하나가 쉬지 않고 하루 동안 쓰는 양이다. */
	public static final int CAPACITY = 120;
	/** 비를 맞는 탱크에 물이 한 칸 차는 시간. 10분이면 한 대가 찬다. */
	static final int RAIN_INTERVAL = 100;
	/** 한 탱크로 합치는 수. */
	static final int LARGEST_GROUP = 64;
	private int water;
	private boolean settled;
	/** 부서지는 중이라 더는 물을 나누지 않는다. */
	private boolean breaking;

	WaterTankBlockEntity(final BlockPos pos, final BlockState state) {
		super(BountifulIrrigation.TANK_ENTITY, pos, state);
	}

	int water() {
		return this.water;
	}

	void tick(final ServerLevel level) {
		if (!this.settled) {
			// 방금 놓았거나 불러왔다. 곁의 탱크와 물을 나눈다
			this.settled = true;
			this.add(level, 0);
		}
		if (Math.floorMod(level.getGameTime() + this.worldPosition.hashCode(), RAIN_INTERVAL) == 0
			&& level.isRainingAt(this.worldPosition.above())) {
			this.add(level, 1);
		}
	}

	/** 이어진 탱크 전체에 물을 더하거나, 음수면 뺀다. 넘치거나 모자란 만큼을 빼고 실제로 바뀐 칸 수를 돌려준다. */
	int add(final ServerLevel level, final int amount) {
		List<WaterTankBlockEntity> group = this.group(level);
		int before = group.stream().mapToInt(tank -> tank.water).sum();
		int after = Math.clamp(before + amount, 0, CAPACITY * group.size());
		share(group, after);
		return after - before;
	}

	boolean hasRoom(final ServerLevel level) {
		return this.group(level).stream().anyMatch(tank -> tank.water < CAPACITY);
	}

	boolean hasWater(final ServerLevel level) {
		return this.group(level).stream().anyMatch(tank -> tank.water > 0);
	}

	private List<WaterTankBlockEntity> group(final ServerLevel level) {
		List<WaterTankBlockEntity> group = new ArrayList<>(List.of(this));
		for (int i = 0; i < group.size(); i++) {
			for (Direction side : Direction.values()) {
				BlockPos beside = group.get(i).worldPosition.relative(side);
				if (group.size() < LARGEST_GROUP && level.isLoaded(beside)
					&& level.getBlockEntity(beside) instanceof WaterTankBlockEntity tank && !tank.breaking && !group.contains(tank)) {
					group.add(tank);
				}
			}
		}
		return group;
	}

	private static void share(final List<WaterTankBlockEntity> group, final int total) {
		TreeMap<Integer, List<WaterTankBlockEntity>> layers = new TreeMap<>();
		group.forEach(tank -> layers.computeIfAbsent(tank.worldPosition.getY(), y -> new ArrayList<>()).add(tank));
		int rest = total;
		for (List<WaterTankBlockEntity> layer : layers.values()) {
			int here = Math.min(rest, CAPACITY * layer.size());
			rest -= here;
			for (int i = 0; i < layer.size(); i++) {
				layer.get(i).set(here / layer.size() + (i < here % layer.size() ? 1 : 0));
			}
		}
	}

	private void set(final int water) {
		if (this.water == water) {
			return;
		}
		this.water = water;
		BlockState state = this.getBlockState().setValue(WaterTankBlock.LEVEL, WaterTankBlock.levelOf(water));
		if (state != this.getBlockState()) {
			this.level.setBlock(this.worldPosition, state, 2);
		}
		this.setChanged();
	}

	/**
	 * 부수면 남은 탱크가 담을 수 있는 만큼 물을 넘겨받는다. 이름은 1.21.5에 생긴 preRemoveSideEffects가 게임 안에서 쓰는 이름이다.
	 * 그래서 1.21.5부터는 게임이 부르고, 그 전에는 WaterTankBlock이 부른다.
	 */
	public void method_66473(final BlockPos pos, final BlockState state) {
		if (this.level instanceof ServerLevel serverLevel) {
			this.breaking = true;
			int rest = this.water;
			for (Direction side : Direction.values()) {
				BlockPos beside = pos.relative(side);
				if (serverLevel.isLoaded(beside) && serverLevel.getBlockEntity(beside) instanceof WaterTankBlockEntity tank) {
					rest -= tank.add(serverLevel, rest);
				}
			}
		}
	}

	@Override
	protected void loadAdditional(final CompoundTag input, final HolderLookup.Provider registries) {
		super.loadAdditional(input, registries);
		this.water = Math.clamp(BountifulIrrigation.readInt(input, "water"), 0, CAPACITY);
	}

	@Override
	protected void saveAdditional(final CompoundTag output, final HolderLookup.Provider registries) {
		super.saveAdditional(output, registries);
		output.putInt("water", this.water);
	}
}
