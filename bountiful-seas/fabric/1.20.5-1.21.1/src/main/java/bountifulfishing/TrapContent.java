package bountifulfishing;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** 통발에 필요한 블록과 화면을 등록한다. */
public final class TrapContent {
	private static final ResourceLocation ID = BountifulFishing.id("fish_trap");

	public static final Block BLOCK = Game.block(
		ID, TrapBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.BARREL).strength(1.0F).noOcclusion()
	);
	public static final Item ITEM = Game.blockItem(ID, p -> new BlockItem(BLOCK, p), new Item.Properties());
	public static final BlockEntityType<TrapBlockEntity> BLOCK_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, ID, FabricBlockEntityTypeBuilder.create(TrapBlockEntity::new, BLOCK).build()
	);
	public static final MenuType<TrapMenu> MENU = Registry.register(BuiltInRegistries.MENU, ID, new MenuType<>(TrapMenu::new, FeatureFlags.VANILLA_SET));

	private TrapContent() {
	}

	static void init() {
	}
}
