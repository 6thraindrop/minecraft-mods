package bountifulfishing;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.fabric.api.registry.CompostableRegistry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;

/** 바다에서 자라는 해초 하나. 목록은 tools/generate.py가 해초.csv로 만든다. */
public record Seaweed(Block block, Item item, Item dried, Habitat habitat) {
	private static final FoodProperties RAW = new FoodProperties.Builder().nutrition(1).saturationModifier(0.1F).build();
	private static final FoodProperties JELLY = new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build();

	private static final float COMPOST_CHANCE = 0.3F;
	public static final List<Seaweed> ALL = load();
	/** 말린 우뭇가사리를 끓여 굳힌 우무. */
	public static final Item AGAR_JELLY = BountifulFishing.registerItem(BountifulFishing.id("agar_jelly"), Item::new, new Item.Properties().food(JELLY));

	static void init() {
		for (Seaweed seaweed : ALL) {
			BiomeModifications.addFeature(
				biome -> seaweed.habitat.fits(biome.getBiomeHolder()),
				GenerationStep.Decoration.VEGETAL_DECORATION,
				ResourceKey.create(Registries.PLACED_FEATURE, seaweed.block.builtInRegistryHolder().key().identifier())
			);
			// 켈프처럼 퇴비통에 넣을 수 있다
			CompostableRegistry.INSTANCE.add(seaweed.item, COMPOST_CHANCE);
			CompostableRegistry.INSTANCE.add(seaweed.dried, COMPOST_CHANCE);
		}
		// 이름을 다시마로 바꾼 바닐라의 켈프도 다른 해초처럼 날로 먹을 수 있다
		DefaultItemComponentEvents.MODIFY.register(context -> context.modify(Items.KELP, components -> {
			components.set(DataComponents.FOOD, RAW);
			components.set(DataComponents.CONSUMABLE, Consumables.DEFAULT_FOOD);
		}));
	}

	private static List<Seaweed> load() {
		List<Seaweed> all = new ArrayList<>();
		for (JsonElement element : BountifulFishing.readList("seaweed")) {
			JsonObject seaweed = element.getAsJsonObject();
			Identifier id = Identifier.parse(seaweed.get("id").getAsString());
			if (!id.getNamespace().equals(BountifulFishing.ID)) {
				// 시설에서만 기르는 바닐라의 다시마
				continue;
			}
			Habitat habitat = Habitat.of(seaweed);
			Block block = Blocks.register(ResourceKey.create(Registries.BLOCK, id), p -> new SeaweedBlock(habitat, p), BlockBehaviour.Properties.ofFullCopy(Blocks.KELP));
			all.add(
				new Seaweed(
					block,
					BountifulFishing.registerItem(id, p -> new BlockItem(block, p.useBlockDescriptionPrefix()), properties().food(RAW)),
					BountifulFishing.registerItem(id.withPrefix("dried_"), Item::new, properties().food(Foods.DRIED_KELP, Consumables.DRIED_KELP)),
					habitat
				)
			);
		}
		return List.copyOf(all);
	}

	private static Item.Properties properties() {
		return new Item.Properties();
	}
}
