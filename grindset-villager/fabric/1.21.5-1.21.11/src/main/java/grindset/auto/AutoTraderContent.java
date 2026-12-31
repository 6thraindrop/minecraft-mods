package grindset.auto;

import grindset.Game;
import grindset.GrindsetVillager;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** 자동 거래기에 필요한 블록과 화면을 등록한다. */
public final class AutoTraderContent {
	public static final AutoTraderBlock BLOCK = Game.block("auto_trader", AutoTraderBlock::new);
	public static final BlockEntityType<AutoTraderBlockEntity> BLOCK_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, GrindsetVillager.id("auto_trader"), Game.blockEntity(AutoTraderBlockEntity::new, BLOCK)
	);
	public static final MenuType<AutoTraderMenu> MENU = Registry.register(
		BuiltInRegistries.MENU, GrindsetVillager.id("auto_trader"), new MenuType<>(AutoTraderMenu::new, FeatureFlags.VANILLA_SET)
	);

	private AutoTraderContent() {
	}

	public static void init() {
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> output.accept(BLOCK));
	}
}
