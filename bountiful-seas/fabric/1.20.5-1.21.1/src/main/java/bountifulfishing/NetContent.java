package bountifulfishing;

import java.util.List;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** 뜰채와 그물, 날치알을 받는 짚단. */
public final class NetContent {

	public static final Item DIP_NET = BountifulFishing.registerItem(
		BountifulFishing.id("dip_net"), DipNetItem::new, Game.tool(64, Items.STRING)
	);
	public static final Item CASTING_NET = BountifulFishing.registerItem(
		BountifulFishing.id("casting_net"), CastingNetItem::new, Game.tool(128, Items.STRING)
	);
	public static final Item FISHING_NET = floating("fishing_net", FishingNetBlock::new);
	public static final Item SPAWNING_STRAW = floating("spawning_straw", SpawningStrawBlock::new);
	public static final Item FLYING_FISH_ROE = BountifulFishing.registerItem(
		BountifulFishing.id("flying_fish_roe"), Item::new, new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build())
	);
	public static final EntityType<ThrownNet> THROWN_NET = Game.entity(
		BountifulFishing.id("thrown_net"), EntityType.Builder.<ThrownNet>of(ThrownNet::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(10)
	);
	public static final List<Item> TOOLS = List.of(DIP_NET, CASTING_NET, FISHING_NET, SPAWNING_STRAW);

	private NetContent() {
	}

	private static Item floating(final String name, final Function<BlockBehaviour.Properties, Block> factory) {
		ResourceLocation id = BountifulFishing.id(name);
		Block block = Game.block(id, factory, FloatingBlock.floating().randomTicks());
		return Game.blockItem(id, p -> new FloatingBlockItem(block, p), new Item.Properties());
	}

	static void init() {
	}
}
