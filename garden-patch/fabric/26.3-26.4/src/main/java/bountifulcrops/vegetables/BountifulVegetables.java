package bountifulcrops.vegetables;

import bountifulcrops.core.CropPack;
import net.fabricmc.api.ModInitializer;

public class BountifulVegetables implements ModInitializer {
	public static final String ID = "garden_patch";

	@Override
	public void onInitialize() {
		CropPack.register(ID);
	}
}
