package bountifulcrops.grains;

import bountifulcrops.core.CropPack;
import net.fabricmc.api.ModInitializer;

public class BountifulGrains implements ModInitializer {
	public static final String ID = "gain_grains";

	@Override
	public void onInitialize() {
		CropPack.register(ID);
	}
}
