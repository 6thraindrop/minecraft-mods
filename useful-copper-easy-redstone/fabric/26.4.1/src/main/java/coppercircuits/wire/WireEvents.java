package coppercircuits.wire;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

public final class WireEvents {
	private WireEvents() {
	}

	public static void init() {
		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof CopperWireBlockEntity) {
				WireNetwork.loaded(level, entity.getBlockPos());
			}
		});
		ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof CopperWireBlockEntity) {
				WireNetwork.unloaded(level, entity.getBlockPos());
			}
		});
		ServerLevelEvents.UNLOAD.register((server, level) -> WireNetwork.forget(level));
		ServerTickEvents.END_LEVEL_TICK.register(WireNetwork::endTick);
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, entity) -> !CopperWireBlock.breakOneFace(level, player, pos, state));
	}
}
