package grindset.station;

import grindset.Game;
import grindset.GrindsetVillager;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** 경계소, 식량창고, 보금자리, 쉼터를 등록한다. */
public final class StationContent {
	public static final Map<Station, StationBlock> BLOCKS = registerBlocks();
	public static final Map<Station, BlockEntityType<?>> BLOCK_ENTITIES = registerBlockEntities();
	public static final ShelterBlock SHELTER = Game.block("shelter", ShelterBlock::new);

	private StationContent() {
	}

	public static void init() {
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
			BLOCKS.values().forEach(output::accept);
			output.accept(SHELTER);
		});
	}

	private static Map<Station, StationBlock> registerBlocks() {
		Map<Station, StationBlock> blocks = new EnumMap<>(Station.class);
		for (Station station : Station.values()) {
			blocks.put(station, Game.block(station.id, properties -> new StationBlock(station, properties)));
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

	private static <T extends BlockEntity & Working> BlockEntityType<T> registerBlockEntity(final Station station, final FabricBlockEntityTypeBuilder.Factory<T> factory) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, GrindsetVillager.id(station.id), Game.blockEntity(factory, BLOCKS.get(station)));
	}
}
