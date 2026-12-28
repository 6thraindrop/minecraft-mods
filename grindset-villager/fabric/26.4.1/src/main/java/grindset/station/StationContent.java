package grindset.station;

import grindset.GrindsetVillager;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** 경계소, 식량창고, 보금자리, 쉼터를 등록한다. */
public final class StationContent {
	public static final Map<Station, StationBlock> BLOCKS = registerBlocks();
	public static final Map<Station, BlockEntityType<?>> BLOCK_ENTITIES = registerBlockEntities();
	public static final ShelterBlock SHELTER = registerBlock("shelter", ShelterBlock::new);

	private StationContent() {
	}

	public static void init() {
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
			BLOCKS.values().forEach(output::accept);
			output.accept(SHELTER);
		});
	}

	private static Map<Station, StationBlock> registerBlocks() {
		Map<Station, StationBlock> blocks = new EnumMap<>(Station.class);
		for (Station station : Station.values()) {
			blocks.put(station, registerBlock(station.id, properties -> new StationBlock(station, properties)));
		}

		return blocks;
	}

	private static Map<Station, BlockEntityType<?>> registerBlockEntities() {
		Map<Station, BlockEntityType<?>> types = new EnumMap<>(Station.class);
		types.put(Station.GUARD_POST, registerBlockEntity(Station.GUARD_POST, GuardPostBlockEntity::new));
		types.put(Station.GRANARY, registerBlockEntity(Station.GRANARY, GranaryBlockEntity::new));
		types.put(Station.FAMILY_HOME, registerBlockEntity(Station.FAMILY_HOME, FamilyHomeBlockEntity::new));
		return types;
	}

	private static <T extends BlockEntity & Working> BlockEntityType<T> registerBlockEntity(final Station station, final BlockEntityType.BlockEntitySupplier<T> factory) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, GrindsetVillager.id(station.id), new BlockEntityType<>(factory, Set.of(BLOCKS.get(station))));
	}

	private static <T extends Block> T registerBlock(final String name, final Function<BlockBehaviour.Properties, T> factory) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, GrindsetVillager.id(name));
		// 피스톤으로 옮기면 등록이 모두 풀리므로 밀리지 않게 한다
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofFullCopy(Blocks.LOOM).noOcclusion().pushReaction(PushReaction.IMMOVEABLE);
		T block = Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, key.identifier());
		Registry.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
		return block;
	}
}
