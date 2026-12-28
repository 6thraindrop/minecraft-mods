package grindset;

import grindset.auto.AutoTraderContent;
import grindset.registry.RegistryContent;
import grindset.station.StationContent;
import java.util.stream.Stream;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

public class GrindsetVillager implements ModInitializer {
	public static final String ID = "grindset_villager";
	/** 이 블록들은 동전 주민 거래 모드에 있다가 나왔다. */
	private static final String OLD_ID = "coin_village_trade";

	public static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
	}

	public static Identifier oldId(final String path) {
		return Identifier.fromNamespaceAndPath(OLD_ID, path);
	}

	@Override
	public void onInitialize() {
		RegistryContent.init();
		AutoTraderContent.init();
		StationContent.init();
		acceptOldNames();
	}

	/** 모드를 나누기 전에 놓은 블록과 가진 아이템이 사라지지 않게 한다. */
	private static void acceptOldNames() {
		Stream.of(RegistryContent.BLOCKS.values().stream(), StationContent.BLOCKS.values().stream(), Stream.of(StationContent.SHELTER, AutoTraderContent.BLOCK))
			.flatMap(blocks -> blocks)
			.map(block -> BuiltInRegistries.BLOCK.getKey((Block)block).getPath())
			.forEach(name -> {
				BuiltInRegistries.BLOCK.addAlias(oldId(name), id(name));
				BuiltInRegistries.ITEM.addAlias(oldId(name), id(name));
				if (BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(id(name))) {
					BuiltInRegistries.BLOCK_ENTITY_TYPE.addAlias(oldId(name), id(name));
				}
			});
		BuiltInRegistries.ITEM.addAlias(oldId("registration_card"), id("registration_card"));
		BuiltInRegistries.DATA_COMPONENT_TYPE.addAlias(oldId("registry_link"), id("registry_link"));
	}
}
