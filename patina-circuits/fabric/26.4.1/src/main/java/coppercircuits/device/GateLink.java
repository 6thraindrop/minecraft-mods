package coppercircuits.device;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.StreamCodec;

/**
 * 소자에 이은 전선 하나.
 *
 * @param side 소자에서 보아 전선이 있는 쪽
 * @param face 전선이 붙은 면
 */
public record GateLink(Direction side, Direction face) {
	static final Codec<GateLink> CODEC = RecordCodecBuilder.create(
		instance -> instance.group(Direction.CODEC.fieldOf("side").forGetter(GateLink::side), Direction.CODEC.fieldOf("face").forGetter(GateLink::face))
			.apply(instance, GateLink::new)
	);
	static final StreamCodec<ByteBuf, GateLink> STREAM_CODEC = StreamCodec.composite(
		Direction.STREAM_CODEC, GateLink::side, Direction.STREAM_CODEC, GateLink::face, GateLink::new
	);
}
