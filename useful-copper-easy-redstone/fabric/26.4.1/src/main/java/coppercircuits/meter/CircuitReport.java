package coppercircuits.meter;

import coppercircuits.CopperCircuits;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/**
 * 회로 측정기의 정보 창에 보일 내용.
 *
 * @param clicked 우클릭한 곳
 * @param entries 이어진 전선과 기기. 신호가 끊긴 전선이 맨 앞이다.
 * @param partial 범위 너머로 더 이어지는지
 */
public record CircuitReport(Entry clicked, List<Entry> entries, boolean partial) implements CustomPacketPayload {
	public static final Type<CircuitReport> TYPE = new Type<>(CopperCircuits.id("circuit_report"));
	public static final StreamCodec<RegistryFriendlyByteBuf, CircuitReport> CODEC = StreamCodec.composite(
		Entry.CODEC, CircuitReport::clicked, Entry.CODEC.apply(ByteBufCodecs.list()), CircuitReport::entries, ByteBufCodecs.BOOL, CircuitReport::partial, CircuitReport::new
	);

	@Override
	public Type<CircuitReport> type() {
		return TYPE;
	}

	/**
	 * 전선 한 줄이나 기기 하나.
	 *
	 * @param lines 늘 보이는 줄
	 * @param details 마우스를 올리면 보이는 줄
	 * @param distance 우클릭한 곳에서 전선을 따라 센 칸 수
	 * @param broken 신호가 약해져 끊긴 전선인지
	 * @param spots 누르면 빛날 자리
	 */
	public record Entry(ItemStack icon, Component title, List<Component> lines, List<Component> details, int distance, boolean broken, List<Spot> spots) {
		static final StreamCodec<RegistryFriendlyByteBuf, Entry> CODEC = StreamCodec.composite(
			ItemStack.STREAM_CODEC, Entry::icon, ComponentSerialization.STREAM_CODEC, Entry::title,
			ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list()), Entry::lines,
			ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list()), Entry::details, ByteBufCodecs.VAR_INT, Entry::distance, ByteBufCodecs.BOOL, Entry::broken,
			Spot.CODEC.apply(ByteBufCodecs.list()), Entry::spots, Entry::new
		);
	}

	/** 빛날 자리. 전선이면 붙은 면이 있고, 기기면 없다. */
	public record Spot(BlockPos pos, Optional<Direction> face) {
		static final StreamCodec<RegistryFriendlyByteBuf, Spot> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, Spot::pos, Direction.STREAM_CODEC.apply(ByteBufCodecs::optional), Spot::face, Spot::new
		);
	}
}
