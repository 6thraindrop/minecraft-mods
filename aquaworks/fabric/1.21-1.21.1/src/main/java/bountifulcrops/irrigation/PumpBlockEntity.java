package bountifulcrops.irrigation;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/**
 * 물에 닿은 펌프는 1초에 한 번 파이프를 따라가며 닿는 스프링클러에 물을 보낸다.
 * 물이 다른 펌프에 닿으면 거기서부터 다시 {@link #REACH}칸을 간다.
 * 스프링클러에 물을 보내는 동안에는 닿은 물을 한 칸씩 퍼 쓰고, 논을 채울 때는 채우는 만큼 쓴다. 닿은 물이 없으면 붙어 있는 탱크의 물을 쓴다.
 * 이어진 모양을 기억해 두지 않으므로 파이프를 바꾸거나 물이 없어져도 따로 고칠 것이 없다.
 */
public class PumpBlockEntity extends BlockEntity {
	/** 펌프 하나가 물을 보내는 파이프 칸 수. */
	public static final int REACH = 32;
	static final int INTERVAL = 20;
	/** 이어진 탱크에 물 한 칸을 채우는 시간. */
	static final int TANK_FILL_INTERVAL = 40;
	/** 물 한 칸으로 스프링클러에 물을 보내는 시간. 논을 채우는 물은 시간이 아니라 칸 수로 센다. */
	static final int WATER_LASTS = 200;
	/** 한 번 받은 물이 이어지는 시간. 펌프가 다음에 물을 보낼 때까지 버틴다. */
	static final int SUPPLY_LASTS = INTERVAL + 10;
	/** 곁의 물이나 다른 펌프에서 받은 물이 이어지는 때까지의 게임 시각. */
	private long suppliedUntil = Long.MIN_VALUE;
	/** 다른 펌프가 물을 보내 주는 때까지의 게임 시각. */
	private long relayedUntil = Long.MIN_VALUE;
	private int sinceTankFill;
	/** 물 한 칸을 스프링클러에 쓴 시간. */
	private int used;

	PumpBlockEntity(final BlockPos pos, final BlockState state) {
		super(BountifulIrrigation.PUMP_ENTITY, pos, state);
	}

	void tick(final ServerLevel level) {
		if (this.suppliedUntil == Long.MIN_VALUE && this.getBlockState().getValue(PumpBlock.PUMPING)) {
			// 방금 불러왔다. 물이 다시 올 때까지 불을 끄지 않는다
			this.supply(level);
		}
		if (Math.floorMod(level.getGameTime() + this.worldPosition.hashCode(), INTERVAL) == 0) {
			this.pump(level);
		}
		boolean supplied = level.getGameTime() <= this.suppliedUntil;
		if (supplied != this.getBlockState().getValue(PumpBlock.PUMPING)) {
			level.setBlock(this.worldPosition, this.getBlockState().setValue(PumpBlock.PUMPING, supplied), 2);
		}
	}

	private void pump(final ServerLevel level) {
		BlockPos water = this.findWater(level);
		// 모아 둔 물은 아낀다. 곁에 다른 물이 있거나 다른 펌프가 물을 보내 주면 쓰지 않는다
		WaterTankBlockEntity tank = water == null && level.getGameTime() > this.relayedUntil ? this.findTank(level) : null;
		if (water == null && tank == null) {
			return;
		}
		this.supply(level);
		Network network = follow(level, this.worldPosition);
		network.sprinklers.forEach(sprinkler -> sprinkler.supply(level));
		network.pumps.forEach(pump -> pump.relay(level));
		// 이번에 쓸 물을 하나로 정한다. 웅덩이의 물을 퍼내는 사이에 탱크의 물까지 쓰지 않는다
		BooleanSupplier source = () -> tank == null ? this.drawPool(level) : tank.add(level, -1) != 0;
		if (!network.sprinklers.isEmpty()) {
			this.used += INTERVAL;
			this.setChanged();
			if (this.used >= WATER_LASTS) {
				this.used = 0;
				source.getAsBoolean();
			}
		}
		network.inlets.forEach(inlet -> inlet.supply(level, source));
		if (water != null) {
			this.fillTanks(level, network.tanks);
		}
	}

	/** 이어진 탱크를 채운다. 퍼 온 물만큼만 찬다. */
	private void fillTanks(final ServerLevel level, final Set<WaterTankBlockEntity> tanks) {
		this.sinceTankFill += INTERVAL;
		if (this.sinceTankFill < TANK_FILL_INTERVAL) {
			return;
		}
		for (WaterTankBlockEntity tank : tanks) {
			if (tank.hasRoom(level)) {
				if (this.drawPool(level)) {
					this.sinceTankFill = 0;
					tank.add(level, 1);
				}
				return;
			}
		}
	}

	/** 닿은 물 한 칸을 양동이로 푼 것처럼 없앤다. 둘레의 물이 넉넉하면 다시 차오른다. 풀 물이 없으면 false. */
	private boolean drawPool(final ServerLevel level) {
		BlockPos water = this.findWater(level);
		if (water == null) {
			return false;
		}
		BlockState state = level.getBlockState(water);
		((BucketPickup)state.getBlock()).pickupBlock(null, level, water, state);
		return true;
	}

	private void supply(final ServerLevel level) {
		this.suppliedUntil = level.getGameTime() + SUPPLY_LASTS;
	}

	private void relay(final ServerLevel level) {
		this.supply(level);
		this.relayedUntil = this.suppliedUntil;
	}

	/**
	 * 퍼 쓸 물이 있는 칸. 펌프에 닿은 고인 물 가운데 양동이로 풀 수 있는 것만 친다.
	 * 얼음은 물이 아니고, 물 작물이나 해초가 자라는 칸도 퍼내면 없어지므로 건드리지 않는다.
	 */
	private @Nullable BlockPos findWater(final ServerLevel level) {
		for (Direction side : Direction.values()) {
			BlockPos beside = this.worldPosition.relative(side);
			if (level.isLoaded(beside)) {
				BlockState state = level.getBlockState(beside);
				if (state.getBlock() instanceof BucketPickup && state.getFluidState().isSourceOfType(Fluids.WATER)) {
					return beside;
				}
			}
		}
		return null;
	}

	private @Nullable WaterTankBlockEntity findTank(final ServerLevel level) {
		for (Direction side : Direction.values()) {
			BlockPos beside = this.worldPosition.relative(side);
			if (level.isLoaded(beside) && level.getBlockEntity(beside) instanceof WaterTankBlockEntity tank && tank.hasWater(level)) {
				return tank;
			}
		}
		return null;
	}

	record Network(
		Set<SprinklerBlockEntity> sprinklers, Set<PumpBlockEntity> pumps, Set<WaterTankBlockEntity> tanks, Set<PaddyInletBlockEntity> inlets
	) {
	}

	private record Step(BlockPos pos, int distance) {
	}

	/** start에서 보낸 물이 닿는 곳을 모두 찾는다. 칸마다 가장 가까운 펌프에서 잰 거리를 적어 두고, 더 가까운 길을 찾으면 다시 이어 간다. */
	static Network follow(final ServerLevel level, final BlockPos start) {
		Set<SprinklerBlockEntity> sprinklers = new HashSet<>();
		Set<PumpBlockEntity> pumps = new HashSet<>();
		Set<WaterTankBlockEntity> tanks = new HashSet<>();
		Set<PaddyInletBlockEntity> inlets = new HashSet<>();
		Long2IntOpenHashMap distances = new Long2IntOpenHashMap();
		distances.defaultReturnValue(Integer.MAX_VALUE);
		Queue<Step> steps = new ArrayDeque<>();
		distances.put(start.asLong(), 0);
		steps.add(new Step(start, 0));
		while (!steps.isEmpty()) {
			Step step = steps.remove();
			BlockState state = level.getBlockState(step.pos);
			if (distances.get(step.pos.asLong()) < step.distance || !(state.getBlock() instanceof WaterPart part)) {
				continue;
			}
			for (Direction side : Direction.values()) {
				BlockPos next = step.pos.relative(side);
				if (!part.joins(state, side) || !level.isLoaded(next)) {
					continue;
				}
				BlockState nextState = level.getBlockState(next);
				if (!WaterPart.joined(nextState, side)) {
					continue;
				}
				int distance = step.distance + 1;
				switch (level.getBlockEntity(next)) {
					case SprinklerBlockEntity sprinkler -> {
						sprinklers.add(sprinkler);
						continue;
					}
					case WaterTankBlockEntity tank -> {
						tanks.add(tank);
						continue;
					}
					case PaddyInletBlockEntity inlet -> {
						inlets.add(inlet);
						continue;
					}
					case PumpBlockEntity pump -> {
						if (!next.equals(start)) {
							pumps.add(pump);
						}
						distance = 0;
					}
					case null, default -> {
						if (distance > REACH || !((WaterPart)nextState.getBlock()).passesWater(nextState)) {
							continue;
						}
					}
				}
				if (distance < distances.get(next.asLong())) {
					distances.put(next.asLong(), distance);
					steps.add(new Step(next, distance));
				}
			}
		}
		return new Network(sprinklers, pumps, tanks, inlets);
	}

	@Override
	protected void loadAdditional(final CompoundTag input, final HolderLookup.Provider registries) {
		super.loadAdditional(input, registries);
		this.used = Math.max(0, input.getInt("used"));
	}

	@Override
	protected void saveAdditional(final CompoundTag output, final HolderLookup.Provider registries) {
		super.saveAdditional(output, registries);
		output.putInt("used", this.used);
	}
}
