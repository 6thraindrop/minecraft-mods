package bountifulcrops.herbs;

import bountifulcrops.core.CropPack;
import net.fabricmc.api.ModInitializer;

public class BountifulHerbs implements ModInitializer {
	public static final String ID = "bountiful_herbs";

	@Override
	public void onInitialize() {
		CropPack.register(ID);
	}
}
