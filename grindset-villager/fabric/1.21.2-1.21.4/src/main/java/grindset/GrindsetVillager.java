package grindset;

import grindset.auto.AutoTraderContent;
import grindset.registry.RegistryContent;
import grindset.station.StationContent;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;

public class GrindsetVillager implements ModInitializer {
	public static final String ID = "grindset_villager";

	public static ResourceLocation id(final String path) {
		return ResourceLocation.fromNamespaceAndPath(ID, path);
	}

	@Override
	public void onInitialize() {
		Game.init();
		Network.init();
		RegistryContent.init();
		AutoTraderContent.init();
		StationContent.init();
	}
}
