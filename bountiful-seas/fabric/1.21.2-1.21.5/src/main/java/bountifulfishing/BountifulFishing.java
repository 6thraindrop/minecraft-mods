package bountifulfishing;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Function;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public class BountifulFishing implements ModInitializer {
	public static final String ID = "bountiful_seas";
	public static final Item IRON_FISHING_ROD = registerItem(
		id("iron_fishing_rod"), p -> new BetterRodItem(2, Items.IRON_INGOT, p), Game.tool(128, Items.IRON_INGOT)
	);
	public static final Item DIAMOND_FISHING_ROD = registerItem(
		id("diamond_fishing_rod"), p -> new BetterRodItem(3, Items.DIAMOND, p), Game.tool(256, Items.DIAMOND)
	);

	public static ResourceLocation id(final String path) {
		return ResourceLocation.fromNamespaceAndPath(ID, path);
	}

	static Item registerItem(final ResourceLocation id, final Function<Item.Properties, Item> factory, final Item.Properties properties) {
		return Game.item(id, factory, properties);
	}

	/** tools/generate.py가 만든 목록 {@code bountiful_seas.<name>.json}을 읽는다. */
	static JsonArray readList(final String name) {
		Path path = FabricLoader.getInstance().getModContainer(ID).orElseThrow().findPath(ID + "." + name + ".json").orElseThrow();
		try (Reader reader = Files.newBufferedReader(path)) {
			return JsonParser.parseReader(reader).getAsJsonArray();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	@Override
	public void onInitialize() {
		Fish.init();
		TrapContent.init();
		Seaweed.init();
		SeaweedFarm.init();
		NetContent.init();
		FishTrades.load();
		Digging.register();
		Registry.register(
			BuiltInRegistries.CREATIVE_MODE_TAB,
			id("fishing"),
			FabricItemGroup.builder()
				.title(Component.translatable("itemGroup." + ID))
				.icon(Fish.ALL.getFirst().item()::getDefaultInstance)
				.displayItems((parameters, output) -> {
					output.accept(IRON_FISHING_ROD);
					output.accept(DIAMOND_FISHING_ROD);
					output.accept(TrapContent.ITEM);
					NetContent.TOOLS.forEach(output::accept);
					for (SeaweedFarm farm : SeaweedFarm.values()) {
						output.accept(farm.item);
					}
					for (Bait bait : Bait.values()) {
						output.accept(bait.item);
					}
					Fish.ALL.forEach(fish -> output.accept(fish.item()));
					output.accept(NetContent.FLYING_FISH_ROE);
					Fish.ALL.stream().map(Fish::cooked).filter(Objects::nonNull).forEach(output::accept);
					Seaweed.ALL.forEach(seaweed -> output.accept(seaweed.item()));
					output.accept(Items.KELP);
					Seaweed.ALL.forEach(seaweed -> output.accept(seaweed.dried()));
					output.accept(Items.DRIED_KELP);
					output.accept(Seaweed.AGAR_JELLY);
				})
				.build()
		);
	}
}
