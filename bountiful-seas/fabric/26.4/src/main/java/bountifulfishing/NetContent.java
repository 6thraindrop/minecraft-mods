package bountifulfishing;

import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** 뜰채와 그물, 날치알을 받는 짚단. */
public final class NetContent {
	private static final ResourceKey<EntityType<?>> THROWN_NET_ID = ResourceKey.create(Registries.ENTITY_TYPE, BountifulFishing.id("thrown_net"));

	public static final Item DIP_NET = BountifulFishing.registerItem(
		BountifulFishing.id("dip_net"), DipNetItem::new, new Item.Properties().durability(64).enchantable(1).repairable(Items.STRING)
	);
	public static final Item CASTING_NET = BountifulFishing.registerItem(
		BountifulFishing.id("casting_net"), CastingNetItem::new, new Item.Properties().durability(128).enchantable(1).repairable(Items.STRING)
	);
	public static final Item FISHING_NET = floating("fishing_net", FishingNetBlock::new);
	public static final Item SPAWNING_STRAW = floating("spawning_straw", SpawningStrawBlock::new);
	public static final Item FLYING_FISH_ROE = BountifulFishing.registerItem(
		BountifulFishing.id("flying_fish_roe"), Item::new, new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build())
	);
	public static final EntityType<ThrownNet> THROWN_NET = Registry.register(
		BuiltInRegistries.ENTITY_TYPE,
		THROWN_NET_ID,
		EntityType.Builder.<ThrownNet>of(ThrownNet::new, MobCategory.MISC).noLootTable().sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(10).build(THROWN_NET_ID)
	);
	public static final List<Item> TOOLS = List.of(DIP_NET, CASTING_NET, FISHING_NET, SPAWNING_STRAW);

	private NetContent() {
	}

	private static Item floating(final String name, final Function<BlockBehaviour.Properties, Block> factory) {
		Identifier id = BountifulFishing.id(name);
		Block block = Blocks.register(ResourceKey.create(Registries.BLOCK, id), factory, FloatingBlock.floating().randomTicks());
		return BountifulFishing.registerItem(id, p -> new FloatingBlockItem(block, p.useBlockDescriptionPrefix()), new Item.Properties());
	}

	static void init() {
	}
}
