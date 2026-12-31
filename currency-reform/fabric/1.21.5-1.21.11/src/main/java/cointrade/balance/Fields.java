package cointrade.balance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.Optional;

/** 적지 않아도 되는 항목. 잘못 적었으면 없는 것으로 보지 않고 오류로 알린다. */
final class Fields {
	private Fields() {
	}

	static <T> MapCodec<Optional<T>> optional(final Codec<T> codec, final String name) {
		return codec.optionalFieldOf(name);
	}

	static <T> MapCodec<T> optional(final Codec<T> codec, final String name, final T usual) {
		return codec.optionalFieldOf(name, usual);
	}
}
