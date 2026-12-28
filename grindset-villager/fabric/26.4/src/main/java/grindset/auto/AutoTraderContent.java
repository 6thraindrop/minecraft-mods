package grindset.auto;

import grindset.GrindsetVillager;
import java.util.Set;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** 자동 거래기에 필요한 블록과 화면을 등록한다. */
public final class AutoTraderContent {
	public static final AutoTraderBlock BLOCK = registerBlock();
	public static final BlockEntityType<AutoTraderBlockEntity> BLOCK_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, GrindsetVillager.id("auto_trader"), new BlockEntityType<>(AutoTraderBlockEntity::new, Set.of(BLOCK))
	);
	public static final MenuType<AutoTraderMenu> MENU = Registry.register(
		BuiltInRegistries.MENU, GrindsetVillager.id("auto_trader"), new MenuType<>(AutoTraderMenu::new, FeatureFlags.VANILLA_SET)
	);

	private AutoTraderContent() {
	}

	public static void init() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> output.accept(BLOCK));
		PayloadTypeRegistry.clientboundPlay().register(AutoTraderViewPayload.TYPE, AutoTraderViewPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(AutoTraderSelectPayload.TYPE, AutoTraderSelectPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(AutoTraderSelectPayload.TYPE, (payload, context) -> {
			if (context.player().containerMenu instanceof AutoTraderMenu menu && menu.containerId == payload.containerId()) {
				menu.select(context.player(), payload);
			}
		});
	}

	private static AutoTraderBlock registerBlock() {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, GrindsetVillager.id("auto_trader"));
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofFullCopy(Blocks.LOOM).noOcclusion().pushReaction(PushReaction.IMMOVEABLE);
		AutoTraderBlock block = Registry.register(BuiltInRegistries.BLOCK, key, new AutoTraderBlock(properties.setId(key)));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, key.identifier());
		Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
		return block;
	}
}
