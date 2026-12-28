package coppercircuits.client;

import coppercircuits.Content;
import coppercircuits.device.GateSettings;
import coppercircuits.meter.CircuitReport;
import coppercircuits.radio.RadioSettings;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;

public class CopperCircuitsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModelLoadingPlugin.register(context -> context.registerBlockStateResolver(Content.WIRE, states -> {
			var model = new WireModel.Unbaked().asRoot();
			states.block().getStateDefinition().getPossibleStates().forEach(state -> states.setModel(state, model));
		}));
		Highlight.init();
		ClientPlayNetworking.registerGlobalReceiver(CircuitReport.TYPE, (payload, context) -> context.client().gui.setScreen(new MeterScreen(payload)));
		ClientPlayNetworking.registerGlobalReceiver(RadioSettings.Open.TYPE, (payload, context) ->
			context.client().gui.setScreen(new RadioScreen(payload, context.client().level.getBlockState(payload.pos()).getBlock().getName()))
		);
		ClientPlayNetworking.registerGlobalReceiver(GateSettings.Open.TYPE, (payload, context) ->
			context.client().gui.setScreen(new GateScreen(payload, context.client().level.getBlockState(payload.pos()).getBlock().getName()))
		);
	}
}
