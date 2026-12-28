package coppercircuits.device;

import coppercircuits.Content;
import coppercircuits.wire.WireNetwork;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/** 판과 블록 소자가 함께 쓰는 동작. 계산은 {@link GateBlockEntity}가 한다. */
public interface Gate extends WireDevice, EntityBlock {
	GateKind kind();

	/** 신호가 나가는 쪽. */
	Direction front(BlockState state);

	/** 소자의 위쪽. 전선의 자리를 왼쪽, 오른쪽으로 부를 때 기준이 된다. */
	Direction top(BlockState state);

	static @Nullable GateBlockEntity entity(final Level level, final BlockPos pos) {
		return level.getBlockEntity(pos) instanceof GateBlockEntity gate ? gate : null;
	}

	@Override
	default int signalToWire(final ServerLevel level, final BlockPos pos, final BlockState state, final Direction side) {
		GateBlockEntity gate = entity(level, pos);
		return gate != null && side == this.front(state) ? gate.output() : 0;
	}

	@Override
	default void wireChanged(final ServerLevel level, final BlockPos pos, final BlockState state) {
		GateBlockEntity gate = entity(level, pos);
		if (gate != null) {
			gate.evaluate(level);
		}
	}

	@Override
	default @Nullable String refuseLink(final ServerLevel level, final BlockPos pos, final BlockState state, final GateLink link) {
		GateBlockEntity gate = entity(level, pos);
		return gate != null && link.side() != this.front(state) && gate.inputs(level).size() >= this.kind().maxInputs ? "full_" + this.kind().id : null;
	}

	@Override
	default @Nullable Component beforeLink(final ServerLevel level, final BlockPos pos, final BlockState state, final GateLink link) {
		if (link.side() == this.front(state)) {
			return Component.translatable("message.useful_copper_easy_redstone.linked_output");
		}

		GateBlockEntity gate = entity(level, pos);
		return gate == null || !this.kind().hasRoles ? null : gate.assignRole(level, link);
	}

	@Override
	default List<Component> describe(final ServerLevel level, final BlockPos pos, final BlockState state) {
		GateBlockEntity gate = entity(level, pos);
		if (gate == null) {
			return List.of();
		}

		Direction front = this.front(state);
		List<Component> lines = new ArrayList<>();
		lines.add(WireDevice.inputsText(gate.inputs(level), (link, strength) -> {
			Component side = sideName(state, link.side());
			return this.kind().hasRoles
				? WireDevice.meterText("input_role", side, strength, roleName(this.kind(), gate.isSecond(link)))
				: WireDevice.meterText("input_side", side, strength);
		}));
		lines.add(WireDevice.outputText(gate.output(), WireNetwork.linksInto(level, pos).keySet().stream().anyMatch(link -> link.side() == front)));
		if (this.kind() == GateKind.TIMER) {
			lines.add(WireDevice.meterText("interval", GateKind.seconds(gate.setting())));
		} else if (this.kind() == GateKind.COUNTER) {
			lines.add(Component.translatable("gui.useful_copper_easy_redstone.counted", gate.count(), gate.setting()));
		}

		return lines;
	}

	default void openSettings(final ServerLevel level, final BlockPos pos, final Player player) {
		GateBlockEntity gate = entity(level, pos);
		if (!this.kind().isConfigurable()) {
			player.sendOverlayMessage(Component.translatable("message.useful_copper_easy_redstone.no_settings"));
		} else if (gate != null && player instanceof ServerPlayer serverPlayer) {
			GateSettings.open(serverPlayer, level, gate);
		}
	}

	/** 역할의 이름. */
	static Component roleName(final GateKind kind, final boolean second) {
		return Component.translatable("gui.useful_copper_easy_redstone.role." + kind.id + (second ? ".second" : ".first"));
	}

	/** 플레이어가 화살표를 기준으로 알아볼 수 있는 자리 이름. */
	static Component sideName(final BlockState state, final Direction side) {
		String name = side.getSerializedName();
		if (state.getBlock() instanceof Gate gate) {
			Direction front = gate.front(state);
			Direction top = gate.top(state);
			if (side == front.getOpposite()) {
				name = "back";
			} else if (front.getAxis() != top.getAxis()) {
				var right = front.getUnitVec3i().cross(top.getUnitVec3i());
				if (side.getAxis() == top.getAxis()) {
					name = side == top ? "top" : "bottom";
				} else {
					name = side.getUnitVec3i().equals(right) ? "right" : "left";
				}
			}
		}

		return Component.translatable("gui.useful_copper_easy_redstone.side." + name);
	}

	@Override
	default BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new GateBlockEntity(pos, state);
	}

	@Override
	@SuppressWarnings("unchecked")
	default <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> type) {
		return type == Content.GATE_BLOCK_ENTITY && level instanceof ServerLevel server
			? (BlockEntityTicker<T>)(BlockEntityTicker<GateBlockEntity>)(ignored, pos, current, gate) -> gate.serverTick(server)
			: null;
	}
}
