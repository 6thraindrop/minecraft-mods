package grindset.registry;

import grindset.Game;
import grindset.GrindsetVillager;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

/** 주민 등록소에 필요한 블록, 아이템, 화면을 등록한다. */
public final class RegistryContent {
	public static final Map<Job, RegistryBlock> BLOCKS = registerBlocks();
	public static final Item CARD = Game.item("registration_card", properties -> new CardItem(properties.stacksTo(1)));
	public static final MenuType<RegistryMenu> MENU = Registry.register(
		BuiltInRegistries.MENU, GrindsetVillager.id("registry"), new MenuType<>(RegistryMenu::new, FeatureFlags.VANILLA_SET)
	);

	private RegistryContent() {
	}

	public static void init() {
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> BLOCKS.forEach((job, block) -> {
			if (job.isAvailable()) {
				output.accept(block);
			}
		}));
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> output.accept(CARD));
		// 주민의 거래 화면이 먼저 열리지 않도록 아이템보다 앞에서 받는다
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> CardItem.useOn(player, hand, entity));
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof Villager && entity.getRemovalReason() != null && entity.getRemovalReason().shouldDestroy()) {
				RegistryBook.get(level.getServer()).remove(entity.getUUID());
			}
		});
	}

	private static Map<Job, RegistryBlock> registerBlocks() {
		Map<Job, RegistryBlock> blocks = new EnumMap<>(Job.class);
		for (Job job : Job.values()) {
			blocks.put(job, Game.block(job.blockName(), properties -> new RegistryBlock(job, properties)));
		}

		return blocks;
	}
}
