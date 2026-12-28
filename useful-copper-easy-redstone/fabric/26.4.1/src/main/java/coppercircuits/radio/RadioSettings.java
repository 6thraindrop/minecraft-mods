package coppercircuits.radio;

import coppercircuits.CopperCircuits;
import coppercircuits.device.GateSettings;
import coppercircuits.device.WireDevice;
import java.util.List;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** 채널 설정 화면과 서버가 주고받는 내용. */
public final class RadioSettings {
	private RadioSettings() {
	}

	/** 서버가 채널 화면을 연다. @param info 지금의 입력, 출력, 거리 */
	public record Open(BlockPos pos, int channel, List<Component> info) implements CustomPacketPayload {
		public static final Type<Open> TYPE = new Type<>(CopperCircuits.id("open_radio"));
		static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, Open::pos, ByteBufCodecs.VAR_INT, Open::channel, ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list()), Open::info, Open::new
		);

		@Override
		public Type<Open> type() {
			return TYPE;
		}
	}

	/** 플레이어가 고른 채널. */
	public record Save(BlockPos pos, int channel) implements CustomPacketPayload {
		public static final Type<Save> TYPE = new Type<>(CopperCircuits.id("save_radio"));
		static final StreamCodec<RegistryFriendlyByteBuf, Save> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, Save::pos, ByteBufCodecs.VAR_INT, Save::channel, Save::new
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
		// 틱 사이에 플레이어가 바꾼 것은 다음 틱이 시작할 때, 틱 중에 바뀐 것은 끝날 때 알린다
		ServerTickEvents.START_LEVEL_TICK.register(level -> Airwaves.of(level).deliver(level));
		ServerTickEvents.END_LEVEL_TICK.register(level -> Airwaves.of(level).deliver(level));
		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof ReceiverBlockEntity receiver) {
				Airwaves.of(level).tune(receiver);
			}
		});
		ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof ReceiverBlockEntity receiver) {
				Airwaves.of(level).untune(receiver);
			}
		});
	}

	static void open(final ServerPlayer player, final ServerLevel level, final BlockPos pos, final BlockState state) {
		if (ServerPlayNetworking.canSend(player, Open.TYPE)) {
			ServerPlayNetworking.send(player, new Open(pos, state.getValue(RadioBlock.CHANNEL), ((WireDevice)state.getBlock()).describe(level, pos, state)));
		}
	}

	private static void save(final ServerPlayer player, final Save payload) {
		if (!GateSettings.mayConfigure(player, payload.pos())) {
			return;
		}

		BlockState state = player.level().getBlockState(payload.pos());
		if (state.getBlock() instanceof RadioBlock) {
			// 채널이 바뀌면 블록이 스스로 다시 계산한다
			player.level().setBlock(payload.pos(), state.setValue(RadioBlock.CHANNEL, Math.clamp(payload.channel(), 0, RadioBlock.MAX_CHANNEL)), Block.UPDATE_CLIENTS);
		}
	}
}
