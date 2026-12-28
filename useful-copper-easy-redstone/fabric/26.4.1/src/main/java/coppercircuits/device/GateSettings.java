package coppercircuits.device;

import coppercircuits.CopperCircuits;
import coppercircuits.wire.Strand;
import coppercircuits.wire.WireNetwork;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;

/** 소자 설정 화면과 서버가 주고받는 내용. */
public final class GateSettings {
	/** 한 소자에 이을 수 있는 전선은 다섯 면에 면마다 다섯 줄을 넘지 않는다. */
	private static final int MAX_LINKS = 25;

	private GateSettings() {
	}

	/** 이은 전선 하나의 색과 역할. */
	public record Input(GateLink link, Optional<DyeColor> coat, boolean second) {
		static final StreamCodec<RegistryFriendlyByteBuf, Input> CODEC = StreamCodec.composite(
			GateLink.STREAM_CODEC, Input::link, DyeColor.STREAM_CODEC.apply(ByteBufCodecs::optional), Input::coat, ByteBufCodecs.BOOL, Input::second, Input::new
		);
	}

	/** 서버가 설정 화면을 연다. */
	public record Open(BlockPos pos, GateKind kind, int setting, int count, List<Input> inputs) implements CustomPacketPayload {
		public static final Type<Open> TYPE = new Type<>(CopperCircuits.id("open_gate"));
		static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, Open::pos, GateKind.STREAM_CODEC, Open::kind, ByteBufCodecs.VAR_INT, Open::setting, ByteBufCodecs.VAR_INT, Open::count,
			Input.CODEC.apply(ByteBufCodecs.list(MAX_LINKS)), Open::inputs, Open::new
		);

		@Override
		public Type<Open> type() {
			return TYPE;
		}
	}

	/** 플레이어가 정한 설정. */
	public record Save(BlockPos pos, int setting, List<GateLink> second) implements CustomPacketPayload {
		public static final Type<Save> TYPE = new Type<>(CopperCircuits.id("save_gate"));
		static final StreamCodec<RegistryFriendlyByteBuf, Save> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, Save::pos, ByteBufCodecs.VAR_INT, Save::setting, GateLink.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_LINKS)), Save::second, Save::new
		);

		@Override
		public Type<Save> type() {
			return TYPE;
		}
	}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(Open.TYPE, Open.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Save.TYPE, Save.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Save.TYPE, (payload, context) -> save(context.player(), payload));
	}

	static void open(final ServerPlayer player, final ServerLevel level, final GateBlockEntity gate) {
		List<Input> inputs = gate.inputs(level).keySet().stream().map(link -> {
			Strand strand = WireNetwork.strandAt(level, gate.getBlockPos().relative(link.side()), link.face());
			return new Input(link, Optional.ofNullable(strand.coat()), gate.isSecond(link));
		}).toList();
		if (ServerPlayNetworking.canSend(player, Open.TYPE)) {
			ServerPlayNetworking.send(player, new Open(gate.getBlockPos(), gate.kind(), gate.setting(), gate.count(), inputs));
		}
	}

	/** 화면을 연 뒤에 멀어졌거나 고칠 수 없는 곳이면 거짓이다. */
	public static boolean mayConfigure(final ServerPlayer player, final BlockPos pos) {
		ServerLevel level = player.level();
		return player.mayBuild() && player.isWithinBlockInteractionRange(pos, 4) && level.isLoaded(pos) && level.mayInteract(player, pos);
	}

	private static void save(final ServerPlayer player, final Save payload) {
		ServerLevel level = player.level();
		if (!mayConfigure(player, payload.pos())) {
			return;
		}

		GateBlockEntity gate = Gate.entity(level, payload.pos());
		if (gate != null && gate.kind().isConfigurable()) {
			gate.configure(level, payload.setting(), Set.copyOf(payload.second()));
		}
	}
}
