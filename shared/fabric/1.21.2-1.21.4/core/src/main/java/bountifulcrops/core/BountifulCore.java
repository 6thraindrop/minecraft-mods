package bountifulcrops.core;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class BountifulCore implements ModInitializer {
	public static final String ID = "shared_soil";
	public static final Block TRELLIS = Game.block(id("trellis"), TrellisBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING).sound(SoundType.WOOD));
	public static final Item TRELLIS_ITEM = Game.blockItem(id("trellis"), TRELLIS, null);
	/** 9x9 안에서 높이가 2칸까지 다른 유리 블록을 온실 지붕으로 만든다. */
	public static final Block GREENHOUSE = Game.block(id("greenhouse"), Block::new, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS));
	public static final Item GREENHOUSE_ITEM = Game.blockItem(
		id("greenhouse"),
		GREENHOUSE,
		Component.translatable("tooltip." + ID + ".greenhouse", 2 * Growing.GREENHOUSE_RANGE + 1, 2 * Growing.GREENHOUSE_RANGE + 1, Growing.GREENHOUSE_HEIGHT)
	);
	public static final Block WITHERED_CROP = Game.block(id("withered_crop"), WitheredCropBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DEAD_BUSH).noLootTable());

	@Override
	public void onInitialize() {
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
			if (CropPack.hasTrellisCrops()) {
				output.accept(TRELLIS_ITEM);
			}
			if (Growing.GREENHOUSE_IS_USEFUL) {
				output.accept(GREENHOUSE_ITEM);
			}
		});
		CropTrades.load();
		VanillaCrops.register();
		GrassSeedDrops.register();
	}

	private static ResourceLocation id(final String path) {
		return ResourceLocation.fromNamespaceAndPath(ID, path);
	}
}
