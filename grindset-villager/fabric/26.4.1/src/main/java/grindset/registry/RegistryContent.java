package grindset.registry;

import grindset.GrindsetVillager;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** 주민 등록소에 필요한 블록, 아이템, 화면을 등록한다. */
public final class RegistryContent {
	/** 등록증이 연결된 등록소의 자리. */
	public static final DataComponentType<GlobalPos> LINK = Registry.register(
		BuiltInRegistries.DATA_COMPONENT_TYPE,
		GrindsetVillager.id("registry_link"),
		DataComponentType.<GlobalPos>builder().persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC).build()
	);
	public static final Map<Job, RegistryBlock> BLOCKS = registerBlocks();
	public static final Item CARD = registerCard();
	public static final MenuType<RegistryMenu> MENU = Registry.register(
		BuiltInRegistries.MENU, GrindsetVillager.id("registry"), new MenuType<>(RegistryMenu::new, FeatureFlags.VANILLA_SET)
	);

	private RegistryContent() {
	}

	public static void init() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> BLOCKS.forEach((job, block) -> {
			if (job.isAvailable()) {
				output.accept(block);
			}
		}));
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(output -> output.accept(CARD));
		// 주민의 거래 화면이 먼저 열리지 않도록 아이템보다 앞에서 받는다
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> CardItem.useOn(player, hand, entity));
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			if (entity instanceof Villager && entity.getRemovalReason() != null && entity.getRemovalReason().shouldDestroy()) {
				RegistryBook.get(level.getServer()).remove(entity.getUUID());
			}
		});

		PayloadTypeRegistry.clientboundPlay().register(RegistryViewPayload.TYPE, RegistryViewPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RegistryTradePayload.TYPE, RegistryTradePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(RegistryRemovePayload.TYPE, RegistryRemovePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(RegistryTradePayload.TYPE, (payload, context) -> {
			if (context.player().containerMenu instanceof RegistryMenu menu && menu.containerId == payload.containerId()) {
				menu.trade(payload);
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(RegistryRemovePayload.TYPE, (payload, context) -> {
			if (context.player().containerMenu instanceof RegistryMenu menu && menu.containerId == payload.containerId()) {
				menu.removeMember(payload.villager());
			}
		});
	}

	private static Map<Job, RegistryBlock> registerBlocks() {
		Map<Job, RegistryBlock> blocks = new EnumMap<>(Job.class);
		for (Job job : Job.values()) {
			// 피스톤으로 옮기면 등록이 모두 풀리므로 밀리지 않게 한다
			BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofFullCopy(Blocks.LOOM).noOcclusion().pushReaction(PushReaction.IMMOVEABLE);
			ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, GrindsetVillager.id(job.blockName()));
			RegistryBlock block = Registry.register(BuiltInRegistries.BLOCK, key, new RegistryBlock(job, properties.setId(key)));
			ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, key.identifier());
			Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
			blocks.put(job, block);
		}

		return blocks;
	}

	private static Item registerCard() {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, GrindsetVillager.id("registration_card"));
		return Registry.register(BuiltInRegistries.ITEM, key, new CardItem(new Item.Properties().stacksTo(1).setId(key)));
	}
}
