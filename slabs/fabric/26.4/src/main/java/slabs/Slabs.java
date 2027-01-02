package slabs;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.fabricmc.fabric.api.registry.OxidizableBlocksRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.WeatheringCopper;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.WeatheringCopperCollection;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import org.jspecify.annotations.Nullable;

/** 바닐라 반블록마다 중앙 반블록, 세로 반블록, 미니를 하나씩 만든다. */
public class Slabs implements ModInitializer {
	public static final String MOD_ID = "slabs";
	/** 바닐라 반블록에서 나온 세 블록. */
	public static final Map<Block, Family> FAMILIES = new LinkedHashMap<>();
	/** 미니는 반블록의 1/4이므로 타는 시간도 1/4이다. */
	private static final ResourceKey<ContextIntProvider> WOOD_MINI_FUEL = ResourceKey.create(Registries.CONTEXT_INT_PROVIDER, id("cooking/time_wood_minis"));
	private static final ResourceKey<ContextIntProvider> WOOL_MINI_FUEL = ResourceKey.create(Registries.CONTEXT_INT_PROVIDER, id("cooking/time_wool_minis"));
	public static BlockEntityType<MiniBlockEntity> MINI_BLOCK_ENTITY;

	public record Family(MiddleSlabBlock middle, VerticalSlabBlock vertical, MiniBlock mini) {
	}

	public static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	/** 이 반블록의 중앙 모습. 다른 모드의 반블록이면 없다. */
	public static @Nullable MiddleSlabBlock middle(final Block slab) {
		Family family = FAMILIES.get(slab);
		return family == null ? null : family.middle;
	}

	@Override
	public void onInitialize() {
		for (Block slab : vanillaSlabs()) {
			FAMILIES.put(slab, register(slab));
		}

		MINI_BLOCK_ENTITY = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE, id("mini"),
			new BlockEntityType<>(MiniBlockEntity::new, FAMILIES.values().stream().map(Family::mini).collect(Collectors.toUnmodifiableSet()))
		);
		linkCopper();
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("slabs"), FabricCreativeModeTab.builder()
			.title(Component.translatable("itemGroup.slabs"))
			.icon(() -> FAMILIES.get(Blocks.OAK_SLAB).vertical.asItem().getDefaultInstance())
			.displayItems((parameters, output) -> {
				FAMILIES.values().forEach(family -> output.accept(family.vertical));
				FAMILIES.values().forEach(family -> output.accept(family.mini));
			})
			.build());
	}

	/** 얻을 수 없는 석화된 참나무 반블록은 뺀다. */
	private static List<Block> vanillaSlabs() {
		List<Block> slabs = new ArrayList<>();
		for (Block block : BuiltInRegistries.BLOCK) {
			if (block instanceof SlabBlock && block != Blocks.PETRIFIED_OAK_SLAB && BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(Identifier.DEFAULT_NAMESPACE)) {
				slabs.add(block);
			}
		}

		return slabs;
	}

	private static Family register(final Block slab) {
		String material = BuiltInRegistries.BLOCK.getKey(slab).getPath().replaceFirst("_slab$", "");
		WeatherState age = slab instanceof WeatheringCopper copper ? copper.getAge() : null;
		// 이름과 전리품은 바닐라 반블록의 것을 그대로 쓴다
		MiddleSlabBlock middle = block(
			material + "_middle_slab", properties -> age == null ? new MiddleSlabBlock(slab, properties) : new Copper.Middle(age, slab, properties),
			copy(slab).overrideDescription(slab.getDescriptionId()).overrideLootTable(slab.getLootTable())
		);
		VerticalSlabBlock vertical = block(
			material + "_vertical_slab", properties -> age == null ? new VerticalSlabBlock(properties) : new Copper.Vertical(age, properties), copy(slab)
		);
		MiniBlock mini = block(
			material + "_mini", properties -> age == null ? new MiniBlock(properties) : new Copper.Mini(age, properties), copy(slab).dynamicShape()
		);
		Item.Properties verticalItem = new Item.Properties();
		Item.Properties miniItem = new Item.Properties();
		FlammableBlockRegistry flammable = FlammableBlockRegistry.getDefaultInstance();
		FlammableBlockRegistry.Entry burning = flammable.get(slab);
		if (burning != null && burning.getBurnOdds() > 0) {
			for (Block block : List.of(middle, vertical, mini)) {
				flammable.add(block, burning);
			}

			boolean wool = Blocks.WOOL_SLAB.asList().contains(slab);
			verticalItem.cookingFuel(wool ? ContextIntProviders.COOKING_TIME_WOOL_SLABS : ContextIntProviders.COOKING_TIME_WOOD_SLABS);
			miniItem.cookingFuel(wool ? WOOL_MINI_FUEL : WOOD_MINI_FUEL);
		}

		item(vertical, properties -> new BlockItem(vertical, properties), verticalItem);
		item(mini, properties -> new MiniItem(mini, properties), miniItem);
		return new Family(middle, vertical, mini);
	}

	private static BlockBehaviour.Properties copy(final Block slab) {
		return BlockBehaviour.Properties.ofFullCopy(slab);
	}

	private static <T extends Block> T block(final String name, final Function<BlockBehaviour.Properties, T> factory, final BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, factory.apply(properties.setId(key)));
	}

	private static void item(final Block block, final Function<Item.Properties, BlockItem> factory, final Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, BuiltInRegistries.BLOCK.getKey(block));
		BlockItem item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key).useBlockDescriptionPrefix()));
		item.registerBlocks(Item.BY_BLOCK, item);
	}

	/** 녹슬고, 도끼로 긁고, 밀랍을 입히는 것을 바닐라 구리 반블록처럼 잇는다. */
	private static void linkCopper() {
		for (Function<Family, Block> part : List.<Function<Family, Block>>of(Family::middle, Family::vertical, Family::mini)) {
			OxidizableBlocksRegistry.registerWeatheringCopperBlocks(Blocks.CUT_COPPER_SLAB.map(slab -> part.apply(FAMILIES.get(slab))));
		}
	}
}
