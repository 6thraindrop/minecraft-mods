package coppercircuits.device;

import coppercircuits.Content;
import coppercircuits.wire.Turnable;
import coppercircuits.wire.WireNetwork;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.UnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * 소자의 입력을 계산하고 기억한다.
 * 결과는 0.1초 뒤의 출력으로 예약하므로, 같은 틱에 여러 신호가 바뀌어도 순서와 상관없이 답이 같다.
 */
public class GateBlockEntity extends BlockEntity implements Turnable {
	private static final int PULSE = 2;
	private static final int FULL = 15;

	private final DelayedOutput output = new DelayedOutput();
	private int setting;
	/** 두 번째 역할(끄기, 0으로 되돌리기)을 맡은 전선. */
	private final Set<GateLink> second = new HashSet<>();
	/** 카운터가 마지막으로 본 전선과, 그중 켜져 있던 전선. */
	private final Set<GateLink> known = new HashSet<>();
	private final Set<GateLink> wasOn = new HashSet<>();
	/** 래치가 기억한 세기. */
	private int memory;
	private int count;
	/** 타이머가 다음 신호까지 남긴 틱. */
	private int remaining;
	/** 다음 틱에 다시 계산해야 하는지. 막 불러왔거나, 옆 청크가 없어 계산을 미뤘을 때다. */
	private boolean stale = true;

	public GateBlockEntity(final BlockPos pos, final BlockState state) {
		super(Content.GATE_BLOCK_ENTITY, pos, state);
		this.setting = this.kind().initial;
		this.remaining = this.setting;
	}

	private Gate gate() {
		return (Gate)this.getBlockState().getBlock();
	}

	GateKind kind() {
		return this.gate().kind();
	}

	public int output() {
		return this.output.strength();
	}

	public int setting() {
		return this.setting;
	}

	public int count() {
		return this.count;
	}

	public boolean isSecond(final GateLink link) {
		return this.second.contains(link);
	}

	/** 앞쪽을 뺀 곳에 이은 전선과 그 세기. */
	public Map<GateLink, Integer> inputs(final ServerLevel level) {
		Map<GateLink, Integer> links = WireNetwork.linksInto(level, this.worldPosition);
		links.keySet().removeIf(link -> link.side() == this.gate().front(this.getBlockState()));
		return links;
	}

	// ---- 계산 ----

	void evaluate(final ServerLevel level) {
		// 옆 청크가 아직 없으면 거기 이은 전선을 빼놓고 세게 되므로 미룬다
		this.stale = !Direction.stream().allMatch(side -> level.isLoaded(this.worldPosition.relative(side)));
		if (this.stale) {
			return;
		}

		Map<GateLink, Integer> inputs = this.inputs(level);
		int strongest = inputs.values().stream().mapToInt(Integer::intValue).max().orElse(0);
		long on = inputs.values().stream().filter(strength -> strength > 0).count();
		switch (this.kind()) {
			case AND -> this.plan(level, on == inputs.size() ? strongest : 0);
			case OR -> this.plan(level, strongest);
			case NOT -> this.plan(level, on == 0 ? FULL : 0);
			case XOR -> this.plan(level, on == 1 ? strongest : 0);
			case LATCH -> this.latch(level, inputs);
			case COUNTER -> this.count(level, inputs);
			case TIMER -> {
				// 멈출지는 틱마다 직접 본다
			}
		}
	}

	private void latch(final ServerLevel level, final Map<GateLink, Integer> inputs) {
		int set = 0;
		boolean reset = false;
		for (Map.Entry<GateLink, Integer> input : inputs.entrySet()) {
			if (this.isSecond(input.getKey())) {
				reset |= input.getValue() > 0;
			} else {
				set = Math.max(set, input.getValue());
			}
		}

		if (reset || set > 0) {
			this.memory = reset ? 0 : set;
			this.setChanged();
		}

		this.plan(level, this.memory);
	}

	private void count(final ServerLevel level, final Map<GateLink, Integer> inputs) {
		boolean reset = inputs.entrySet().stream().anyMatch(input -> this.isSecond(input.getKey()) && input.getValue() > 0);
		int last = 0;
		for (Map.Entry<GateLink, Integer> input : inputs.entrySet()) {
			GateLink link = input.getKey();
			boolean rises = input.getValue() > 0 && this.known.contains(link) && !this.wasOn.contains(link);
			if (rises && !reset && !this.isSecond(link)) {
				this.count++;
				last = Math.max(last, input.getValue());
			}
		}

		this.known.clear();
		this.known.addAll(inputs.keySet());
		this.wasOn.clear();
		inputs.forEach((link, strength) -> {
			if (strength > 0) {
				this.wasOn.add(link);
			}
		});
		if (reset) {
			this.count = 0;
		} else if (last > 0 && this.count >= this.setting) {
			this.count = 0;
			this.plan(level, last);
			this.output.then(level.getGameTime() + DelayedOutput.DELAY + PULSE, 0);
		}

		this.setChanged();
	}

	private void plan(final ServerLevel level, final int strength) {
		if (this.output.plan(level.getGameTime(), strength)) {
			this.setChanged();
		}
	}

	void serverTick(final ServerLevel level) {
		if (this.stale) {
			this.evaluate(level);
		}

		if (this.kind() == GateKind.TIMER) {
			this.runTimer(level);
		}

		if (this.output.advance(level.getGameTime())) {
			this.emit(level);
		}
	}

	private void runTimer(final ServerLevel level) {
		if (this.inputs(level).values().stream().anyMatch(strength -> strength > 0)) {
			return;
		}

		if (--this.remaining <= 0) {
			this.remaining = this.setting;
			this.output.cancel();
			this.output.then(level.getGameTime(), FULL);
			this.output.then(level.getGameTime() + PULSE, 0);
		}

		this.setChanged();
	}

	private void emit(final ServerLevel level) {
		this.setChanged();
		BlockState state = this.getBlockState();
		boolean on = this.output() > 0;
		if (state.getValue(BlockStateProperties.POWERED) != on) {
			level.setBlock(this.worldPosition, state.setValue(BlockStateProperties.POWERED, on), Block.UPDATE_CLIENTS);
		}

		WireNetwork.deviceChanged(level, this.worldPosition, this.gate().front(state));
	}

	// ---- 설정 ----

	/** 새로 이을 전선의 역할을 정한다. 첫 전선 다음에는 아직 없는 역할을 맡긴다. */
	Component assignRole(final ServerLevel level, final GateLink link) {
		List<GateLink> others = new ArrayList<>(this.inputs(level).keySet());
		others.remove(link);
		boolean toSecond = !others.isEmpty() && others.stream().noneMatch(this::isSecond);
		if (toSecond) {
			this.second.add(link);
		} else {
			this.second.remove(link);
		}

		// 새로 이은 전선이 이미 켜져 있어도 한 번으로 세지 않는다
		this.known.remove(link);
		this.setChanged();
		return Component.translatable("message.patina_circuits.linked_as", Gate.roleName(this.kind(), toSecond));
	}

	public void configure(final ServerLevel level, final int newSetting, final Set<GateLink> newSecond) {
		int clamped = this.kind().clamp(newSetting);
		if (clamped != this.setting) {
			this.setting = clamped;
			this.remaining = clamped;
			this.count = Math.min(this.count, clamped - 1);
		}

		if (this.kind().hasRoles) {
			this.second.clear();
			this.second.addAll(newSecond);
			this.second.retainAll(this.inputs(level).keySet());
		}

		this.setChanged();
		this.evaluate(level);
	}

	@Override
	public void turn(final UnaryOperator<Direction> turn) {
		for (Set<GateLink> links : List.of(this.second, this.known, this.wasOn)) {
			List<GateLink> turned = links.stream().map(link -> new GateLink(turn.apply(link.side()), turn.apply(link.face()))).toList();
			links.clear();
			links.addAll(turned);
		}

		this.setChanged();
	}

	// ---- 저장 ----

	@Override
	protected void saveAdditional(final ValueOutput output) {
		super.saveAdditional(output);
		this.output.save(output);
		output.putInt("setting", this.setting);
		output.putInt("memory", this.memory);
		output.putInt("count", this.count);
		output.putInt("remaining", this.remaining);
		output.store("second", GateLink.CODEC.listOf(), List.copyOf(this.second));
		output.store("known", GateLink.CODEC.listOf(), List.copyOf(this.known));
		output.store("was_on", GateLink.CODEC.listOf(), List.copyOf(this.wasOn));
	}

	@Override
	protected void loadAdditional(final ValueInput input) {
		super.loadAdditional(input);
		this.output.load(input);
		this.setting = this.kind().clamp(input.getIntOr("setting", this.kind().initial));
		this.memory = Math.clamp(input.getIntOr("memory", 0), 0, FULL);
		this.count = input.getIntOr("count", 0);
		this.remaining = input.getIntOr("remaining", this.setting);
		load(input, "second", this.second);
		load(input, "known", this.known);
		load(input, "was_on", this.wasOn);
	}

	private static void load(final ValueInput input, final String key, final Set<GateLink> links) {
		links.clear();
		links.addAll(input.read(key, GateLink.CODEC.listOf()).orElse(List.of()));
	}
}
