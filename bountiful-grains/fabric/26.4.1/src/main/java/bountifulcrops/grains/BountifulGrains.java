package bountifulcrops.grains;

import bountifulcrops.core.CropPack;
import net.fabricmc.api.ModInitializer;

public class BountifulGrains implements ModInitializer {
	public static final String ID = "bountiful_grains";

	@Override
	public void onInitialize() {
		CropPack.register(ID);
	}
}
