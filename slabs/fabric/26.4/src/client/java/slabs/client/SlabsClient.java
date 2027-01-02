package slabs.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import slabs.Slabs;

public class SlabsClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ModelLoadingPlugin.register(context -> Slabs.FAMILIES.values().forEach(family ->
			context.registerBlockStateResolver(family.mini(), states -> {
				var model = new MiniModel.Unbaked(family.mini()).asRoot();
				states.block().getStateDefinition().getPossibleStates().forEach(state -> states.setModel(state, model));
			})
		));
		GhostOutline.init();
	}
}
