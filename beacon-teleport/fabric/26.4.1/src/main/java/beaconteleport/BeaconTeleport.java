package beaconteleport;

import beaconteleport.network.BeaconListPayload;
import beaconteleport.network.RenamePayload;
import beaconteleport.network.RequestListPayload;
import beaconteleport.network.TeleportPayload;
import beaconteleport.network.UpdateSettingsPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BeaconTeleport implements ModInitializer {
	public static final String MOD_ID = "beaconteleport";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ServerLifecycleEvents.SERVER_STARTING.register(server -> {
			TeleportSettings.load(server);
			Cooldown.clear();
			TeleportService.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(ListUpdates::tick);
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damage, blocked) -> {
			if (entity instanceof ServerPlayer player && damage > 0.0F) {
				TeleportService.onDamaged(player);
			}
		});

		PayloadTypeRegistry.serverboundPlay().register(RequestListPayload.TYPE, RequestListPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(TeleportPayload.TYPE, TeleportPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(UpdateSettingsPayload.TYPE, UpdateSettingsPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RenamePayload.TYPE, RenamePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().registerLarge(BeaconListPayload.TYPE, BeaconListPayload.CODEC, BeaconListPayload.MAX_PACKET_SIZE);

		ServerPlayNetworking.registerGlobalReceiver(RequestListPayload.TYPE, (payload, context) ->
			TeleportService.requestList(context.player(), payload.containerId()));
		ServerPlayNetworking.registerGlobalReceiver(TeleportPayload.TYPE, (payload, context) ->
			TeleportService.teleport(context.player(), payload.containerId(), payload.target()));
		ServerPlayNetworking.registerGlobalReceiver(UpdateSettingsPayload.TYPE, (payload, context) ->
			TeleportService.updateSettings(context.player(), payload.containerId(), payload.settings()));
		ServerPlayNetworking.registerGlobalReceiver(RenamePayload.TYPE, (payload, context) ->
			TeleportService.rename(context.player(), payload.containerId(), payload.name()));
	}
}
