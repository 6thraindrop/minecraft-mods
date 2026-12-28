package coppercircuits.device;

import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** 소자의 종류와, 종류마다 다른 설정 범위. */
public enum GateKind {
	AND("and", Integer.MAX_VALUE, false, 0, 0, 0),
	OR("or", Integer.MAX_VALUE, false, 0, 0, 0),
	NOT("not", 1, false, 0, 0, 0),
	XOR("xor", 2, false, 0, 0, 0),
	/** 역할: 켜기, 끄기. */
	LATCH("latch", Integer.MAX_VALUE, true, 0, 0, 0),
	/** 설정: 신호를 내는 간격(틱). */
	TIMER("timer", Integer.MAX_VALUE, false, 4, 1200, 20),
	/** 설정: 신호를 낼 횟수. 역할: 횟수 세기, 0으로 되돌리기. */
	COUNTER("counter", Integer.MAX_VALUE, true, 1, 64, 10);

	static final StreamCodec<ByteBuf, GateKind> STREAM_CODEC = ByteBufCodecs.idMapper(id -> values()[Math.floorMod(id, values().length)], GateKind::ordinal);
	public final String id;
	final int maxInputs;
	/** 전선마다 두 역할 중 하나를 정하는지. */
	public final boolean hasRoles;
	public final int min;
	public final int max;
	final int initial;

	GateKind(final String id, final int maxInputs, final boolean hasRoles, final int min, final int max, final int initial) {
		this.id = id;
		this.maxInputs = maxInputs;
		this.hasRoles = hasRoles;
		this.min = min;
		this.max = max;
		this.initial = initial;
	}

	/** 숫자로 정하는 설정이 있는지. */
	public boolean hasSetting() {
		return this.max > 0;
	}

	boolean isConfigurable() {
		return this.hasRoles || this.hasSetting();
	}

	/** 틱을 초로 적은 글자. */
	public static String seconds(final int ticks) {
		return ticks % 20 == 0 ? Integer.toString(ticks / 20) : String.format(Locale.ROOT, "%.1f", ticks / 20.0);
	}

	int clamp(final int setting) {
		return Math.clamp(setting, this.min, this.max);
	}
}
