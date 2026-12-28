package coppercircuits.device;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayDeque;
import java.util.List;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** 0.1초 늦게 바뀌는 출력. 같은 틱에 입력이 여러 번 바뀌어도 마지막 계산만 남고, 짧은 신호도 그대로 나간다. */
public final class DelayedOutput {
	static final int DELAY = 2;
	private static final int FULL = 15;

	/** 정한 시각에 바뀔 출력. */
	private record Change(long time, int strength) {
		static final Codec<Change> CODEC = RecordCodecBuilder.create(
			instance -> instance.group(Codec.LONG.fieldOf("time").forGetter(Change::time), Codec.INT.fieldOf("strength").forGetter(Change::strength))
				.apply(instance, Change::new)
		);
	}

	private final ArrayDeque<Change> planned = new ArrayDeque<>();
	private int strength;

	public int strength() {
		return this.strength;
	}

	/** 0.1초 뒤의 출력을 정한다. 그 시각이나 그 뒤로 예약한 것은 버린다. @return 새로 예약했는지 */
	public boolean plan(final long now, final int next) {
		long time = now + DELAY;
		this.planned.removeIf(change -> change.time() >= time);
		int before = this.planned.isEmpty() ? this.strength : this.planned.getLast().strength();
		if (before == next) {
			return false;
		}

		this.planned.add(new Change(time, next));
		return true;
	}

	/** 앞서 예약한 것 다음에 하나를 더 예약한다. */
	void then(final long time, final int next) {
		this.planned.add(new Change(time, next));
	}

	void cancel() {
		this.planned.clear();
	}

	/** 때가 된 예약을 내보낸다. @return 출력이 바뀌었는지 */
	public boolean advance(final long now) {
		int before = this.strength;
		while (!this.planned.isEmpty() && this.planned.peek().time() <= now) {
			this.strength = this.planned.poll().strength();
		}

		return this.strength != before;
	}

	public void save(final ValueOutput output) {
		output.putInt("output", this.strength);
		output.store("planned", Change.CODEC.listOf(), List.copyOf(this.planned));
	}

	public void load(final ValueInput input) {
		this.strength = Math.clamp(input.getIntOr("output", 0), 0, FULL);
		this.planned.clear();
		this.planned.addAll(input.read("planned", Change.CODEC.listOf()).orElse(List.of()));
	}
}
