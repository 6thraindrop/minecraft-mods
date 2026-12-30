package bountifulcrops.mushrooms;

import bountifulcrops.core.CropPack;
import bountifulcrops.core.OldModels;
import net.fabricmc.api.ModInitializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class BountifulMushrooms implements ModInitializer {
	public static final String ID = "fungi_folk";

	@Override
	public void onInitialize() {
		CropPack.register(ID, pack -> pack.blockWithItem("mushroom_substrate", Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT)));
		OldModels.enableIn1215(ID);
	}
}
