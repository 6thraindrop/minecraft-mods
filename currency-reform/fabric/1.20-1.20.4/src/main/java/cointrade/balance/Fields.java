package cointrade.balance;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapLike;
import com.mojang.serialization.RecordBuilder;
import java.util.Optional;
import java.util.stream.Stream;

/** 적지 않아도 되는 항목. 잘못 적었으면 없는 것으로 보지 않고 오류로 알린다. 이 버전의 것은 잘못 적은 것을 그냥 넘긴다. */
final class Fields {
	private Fields() {
	}

	static <T> MapCodec<Optional<T>> optional(final Codec<T> codec, final String name) {
		return new MapCodec<>() {
			@Override
			public <V> DataResult<Optional<T>> decode(final DynamicOps<V> ops, final MapLike<V> input) {
				V value = input.get(name);
				return value == null ? DataResult.success(Optional.empty()) : codec.parse(ops, value).map(Optional::of);
			}

			@Override
			public <V> RecordBuilder<V> encode(final Optional<T> value, final DynamicOps<V> ops, final RecordBuilder<V> prefix) {
				return value.isPresent() ? prefix.add(name, codec.encodeStart(ops, value.get())) : prefix;
			}

			@Override
			public <V> Stream<V> keys(final DynamicOps<V> ops) {
				return Stream.of(ops.createString(name));
			}
		};
	}

	static <T> MapCodec<T> optional(final Codec<T> codec, final String name, final T usual) {
		return optional(codec, name).xmap(value -> value.orElse(usual), Optional::of);
	}
}
