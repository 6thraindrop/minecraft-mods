package bountifulcrops.herbs;

import bountifulcrops.core.CropPack;
import net.fabricmc.api.ModInitializer;

public class BountifulHerbs implements ModInitializer {
	public static final String ID = "spice_route";

	@Override
	public void onInitialize() {
		CropPack.register(ID);
	}
}
