package coppercircuits.wire;

import java.util.function.UnaryOperator;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** 한 칸의 한 면에 붙은 전선. 방향을 모아 둔 값은 {@link Direction#get3DDataValue()}번째 비트가 그 방향이다. */
public final class Strand {
	/** 세기 1을 나눈 양. 녹슨 정도마다 칸을 지날 때 줄어드는 양이 정수가 되게 한다. */
	static final int UNIT = 12;
	static final int MAX_CHARGE = 15 * UNIT;

	@Nullable DyeColor coat;
	WeatherState age = WeatherState.UNAFFECTED;
	boolean waxed;
	/** 직접 이은 기기가 있는 방향. */
	int links;
	/** 다른 전선과 이어진 방향. */
	int joined;
	/** 그중 받침 블록의 모서리를 돌아 이어진 방향. */
	int wrapped;
	/** 전선이 뻗어 보이고 신호를 내보내는 방향. */
	int arms;
	/** 전선 바깥에서 받은 신호 세기. */
	int source;
	/** {@link #UNIT}으로 나누기 전의 신호. */
	int charge;
	/** 신호가 들어온 길. 0이면 바깥에서 받았거나 신호가 없다. {@link WireNetwork}가 정한다. */
	int from;

	Strand() {
	}

	Strand(final @Nullable DyeColor coat, final WeatherState age, final boolean waxed) {
		this.coat = coat;
		this.age = age;
		this.waxed = waxed;
	}

	static int bit(final Direction direction) {
		return 1 << direction.get3DDataValue();
	}

	static boolean has(final int mask, final Direction direction) {
		return (mask & bit(direction)) != 0;
	}

	public @Nullable DyeColor coat() {
		return this.coat;
	}

	public WeatherState age() {
		return this.age;
	}

	public boolean waxed() {
		return this.waxed;
	}

	public int strength() {
		return strength(this.charge);
	}

	static int strength(final int charge) {
		return (charge + UNIT - 1) / UNIT;
	}

	public boolean isLinked(final Direction direction) {
		return has(this.links, direction);
	}

	public boolean isJoined(final Direction direction) {
		return has(this.joined, direction);
	}

	boolean canRust() {
		return this.coat == null && !this.waxed && this.age != WeatherState.OXIDIZED;
	}

	/** 한 칸을 지날 때 줄어드는 양. 새 구리는 4칸, 산화되면 1칸마다 세기가 1 줄어든다. */
	int cost() {
		return switch (this.age) {
			case UNAFFECTED -> UNIT / 4;
			case EXPOSED -> UNIT / 3;
			case WEATHERED -> UNIT / 2;
			case OXIDIZED -> UNIT;
		};
	}

	/** 색이 다른 피복끼리는 이어지지 않고, 피복이 없으면 모두와 이어진다. */
	static boolean fits(final @Nullable DyeColor one, final @Nullable DyeColor other) {
		return one == null || other == null || one == other;
	}

	void turn(final UnaryOperator<Direction> turn) {
		this.links = turn(this.links, turn);
		this.joined = turn(this.joined, turn);
		this.wrapped = turn(this.wrapped, turn);
		this.arms = turn(this.arms, turn);
		this.from = WireNetwork.turnCode(this.from, turn);
	}

	private static int turn(final int mask, final UnaryOperator<Direction> turn) {
		int turned = 0;
		for (Direction direction : Direction.values()) {
			turned |= has(mask, direction) ? bit(turn.apply(direction)) : 0;
		}

		return turned;
	}

	void save(final ValueOutput output) {
		output.storeNullable("coat", DyeColor.CODEC, this.coat);
		output.store("age", WeatherState.CODEC, this.age);
		output.putBoolean("waxed", this.waxed);
		output.putInt("links", this.links);
		output.putInt("joined", this.joined);
		output.putInt("wrapped", this.wrapped);
		output.putInt("arms", this.arms);
		output.putInt("source", this.source);
		output.putInt("charge", this.charge);
		output.putInt("from", this.from);
	}

	static Strand load(final ValueInput input) {
		Strand strand = new Strand(
			input.read("coat", DyeColor.CODEC).orElse(null), input.read("age", WeatherState.CODEC).orElse(WeatherState.UNAFFECTED), input.getBooleanOr("waxed", false)
		);
		strand.links = input.getIntOr("links", 0);
		strand.joined = input.getIntOr("joined", 0);
		strand.wrapped = input.getIntOr("wrapped", 0);
		strand.arms = input.getIntOr("arms", 0);
		strand.source = input.getIntOr("source", 0);
		strand.charge = Math.clamp(input.getIntOr("charge", 0), 0, MAX_CHARGE);
		strand.from = input.getIntOr("from", 0);
		return strand;
	}
}
