package coppercircuits.meter;

import coppercircuits.device.WireDevice;
import coppercircuits.wire.CopperWireBlock;
import coppercircuits.wire.WireNetwork;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** 전선이나 기기를 우클릭하면 가까이 이어진 회로의 정보 창을 연다. */
public class CircuitMeterItem extends Item {
	public CircuitMeterItem(final Item.Properties properties) {
		super(properties);
	}

	public static void init() {
		PayloadTypeRegistry.clientboundPlay().register(CircuitReport.TYPE, CircuitReport.CODEC);
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		boolean measurable = level.getBlockState(pos).getBlock() instanceof WireDevice || CopperWireBlock.faceAt(level, pos, context.getClickLocation()) != null;
		if (level instanceof ServerLevel server && context.getPlayer() instanceof ServerPlayer player) {
			CircuitReport report = measure(server, context);
			if (report == null) {
				player.sendOverlayMessage(Component.translatable("message.useful_copper_easy_redstone.nothing_to_measure"));
			} else if (ServerPlayNetworking.canSend(player, CircuitReport.TYPE)) {
				ServerPlayNetworking.send(player, report);
			}
		}

		return measurable ? InteractionResult.SUCCESS : InteractionResult.PASS;
	}

	/** 누른 곳에서 이어진 회로를 잰다. 전선도 기기도 아니면 null이다. */
	public static @Nullable CircuitReport measure(final ServerLevel level, final UseOnContext context) {
		BlockPos pos = context.getClickedPos();
		if (level.getBlockState(pos).getBlock() instanceof WireDevice) {
			return CircuitScanner.fromDevice(level, pos);
		}

		Direction face = CopperWireBlock.faceAt(level, pos, context.getClickLocation());
		return face == null ? null : CircuitScanner.fromWire(level, new WireNetwork.Node(pos, face));
	}
}
