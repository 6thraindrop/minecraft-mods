package grindset;

import grindset.auto.AutoTraderContent;
import grindset.registry.RegistryContent;
import grindset.station.StationContent;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

public class GrindsetVillager implements ModInitializer {
	public static final String ID = "grindset_villager";

	public static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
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
