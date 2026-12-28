package bountifulcrops.others;

import bountifulcrops.core.CropPack;
import net.fabricmc.api.ModInitializer;

public class BountifulOthers implements ModInitializer {
	public static final String ID = "bountiful_others";

	@Override
	public void onInitialize() {
		CropPack.register(ID);
	}
}
