package bountifulcrops.irrigation;

import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/** 펌프, 파이프, 밸브, 물탱크, 논 급수구, 스프링클러를 등록한다. */
public class BountifulIrrigation implements ModInitializer {
	public static final String ID = "aquaworks";

	/** 피스톤에 밀리지 않는 블록. 26.2까지는 BLOCK이라고 불렀다. */
	private static final PushReaction IMMOVEABLE = Stream.of(PushReaction.values())
		.filter(reaction -> reaction.name().equals("IMMOVEABLE") || reaction.name().equals("BLOCK")).findAny().orElseThrow();

	public static final Block PUMP = register(
		"pump", PumpBlock::new, metal(MapColor.COLOR_ORANGE).pushReaction(IMMOVEABLE), "pump", PumpBlockEntity.REACH
	);
	public static final Block PIPE = register("water_pipe", WaterPipeBlock::new, metal(MapColor.COLOR_ORANGE), null);
	public static final Block VALVE = register("valve", ValveBlock::new, metal(MapColor.COLOR_ORANGE), "valve");
	public static final Block TANK = register(
		"water_tank", WaterTankBlock::new, metal(MapColor.COLOR_ORANGE).pushReaction(IMMOVEABLE), "water_tank", WaterTankBlockEntity.CAPACITY
	);
	public static final Block INLET = register(
		"paddy_inlet", PaddyInletBlock::new, metal(MapColor.COLOR_ORANGE).pushReaction(IMMOVEABLE), "paddy_inlet", Paddy.LARGEST
	);
	/** 급수구만 놓을 수 있어 아이템이 없다. */
	public static final Block PADDY_WATER = Blocks.register(
		ResourceKey.create(Registries.BLOCK, id("paddy_water")), PaddyWaterBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)
	);
	public static final Block COPPER_SPRINKLER = sprinkler("copper_sprinkler", 1, 10, MapColor.COLOR_ORANGE);
	public static final Block IRON_SPRINKLER = sprinkler("iron_sprinkler", 2, 20, MapColor.METAL);
	public static final Block GOLDEN_SPRINKLER = sprinkler("golden_sprinkler", 3, 30, MapColor.GOLD);
	public static final Block DIAMOND_SPRINKLER = sprinkler("diamond_sprinkler", 4, 40, MapColor.DIAMOND);
	public static final Block NETHERITE_SPRINKLER = sprinkler("netherite_sprinkler", 7, 50, MapColor.COLOR_BLACK);
	private static final List<Block> SPRINKLERS = List.of(COPPER_SPRINKLER, IRON_SPRINKLER, GOLDEN_SPRINKLER, DIAMOND_SPRINKLER, NETHERITE_SPRINKLER);

	public static final BlockEntityType<PumpBlockEntity> PUMP_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, id("pump"), new BlockEntityType<>(PumpBlockEntity::new, Set.of(PUMP))
	);
	public static final BlockEntityType<WaterTankBlockEntity> TANK_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, id("water_tank"), new BlockEntityType<>(WaterTankBlockEntity::new, Set.of(TANK))
	);
	public static final BlockEntityType<PaddyInletBlockEntity> INLET_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE, id("paddy_inlet"), new BlockEntityType<>(PaddyInletBlockEntity::new, Set.of(INLET))
	);
	public static final BlockEntityType<SprinklerBlockEntity> SPRINKLER_ENTITY = Registry.register(
		BuiltInRegistries.BLOCK_ENTITY_TYPE,
		id("sprinkler"),
		new BlockEntityType<>(SprinklerBlockEntity::new, Set.copyOf(SPRINKLERS))
	);

	@Override
	public void onInitialize() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
			List.of(PUMP, PIPE, VALVE, TANK, INLET).forEach(output::accept);
			SPRINKLERS.forEach(output::accept);
		});
	}

	private static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
	}

	private static BlockBehaviour.Properties metal(final MapColor color) {
		return copperSound(BlockBehaviour.Properties.of().mapColor(color).strength(1.5F, 6.0F)).noOcclusion();
	}

	/** 26.3까지는 블록 소리를 다른 방법으로 넣었다. */
	private static BlockBehaviour.Properties copperSound(final BlockBehaviour.Properties properties) {
		try {
			return properties.sound(BlockSoundSets.COPPER);
		} catch (LinkageError old) {
			try {
				Class<?> type = Class.forName("net.minecraft.world.level.block.SoundType");
				return (BlockBehaviour.Properties)BlockBehaviour.Properties.class.getMethod("sound", type).invoke(properties, type.getField("COPPER").get(null));
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		}
	}

	/** faster는 작물이 몇 % 더 빨리 자라는지. */
	private static Block sprinkler(final String name, final int radius, final int faster, final MapColor color) {
		int width = 2 * radius + 1;
		BlockBehaviour.Properties metal = metal(color).pushReaction(IMMOVEABLE);
		if (IMMOVEABLE.name().equals("BLOCK")) {
			// 26.2까지는 단단한 블록이 아니면 흐르는 물에 떨어져 나간다
			metal.forceSolidOn();
		}
		return register(name, properties -> new SprinklerBlock(radius, faster / 100.0F, properties), metal, "sprinkler", width, width, faster);
	}

	/** tooltip이 있으면 아이템 이름 아래에 그 설명을 붙인다. */
	private static Block register(
		final String name, final Function<BlockBehaviour.Properties, Block> factory, final BlockBehaviour.Properties properties, final String tooltip, final Object... numbers
	) {
		Block block = Blocks.register(ResourceKey.create(Registries.BLOCK, id(name)), factory, properties);
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
		Item.Properties item = new Item.Properties().setId(key).useBlockDescriptionPrefix();
		if (tooltip != null) {
			item.component(DataComponents.LORE, new ItemLore(List.of(
				Component.translatable("tooltip." + ID + "." + tooltip, numbers).withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false))
			)));
		}
		BlockItem blockItem = new BlockItem(block, item);
		blockItem.registerBlocks(Item.BY_BLOCK, blockItem);
		Registry.register(BuiltInRegistries.ITEM, key, blockItem);
		return block;
	}
}
