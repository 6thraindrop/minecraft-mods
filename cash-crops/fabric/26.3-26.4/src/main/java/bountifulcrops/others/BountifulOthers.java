package bountifulcrops.others;

import bountifulcrops.core.CropPack;
import net.fabricmc.api.ModInitializer;

public class BountifulOthers implements ModInitializer {
	public static final String ID = "cash_crops";

	@Override
	public void onInitialize() {
		CropPack.register(ID);
	}
}
