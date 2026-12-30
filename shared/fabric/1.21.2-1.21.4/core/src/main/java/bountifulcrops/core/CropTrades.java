package bountifulcrops.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** 작물 거래. 이 버전에는 거래가 데이터 파일이 아니라서, 설치한 모드마다 {@code <모드 ID>.trades.json}을 읽는다. 바닐라 거래 목록에 섞지 않고 따로 더해서, 작물이 많아도 원래 거래가 밀려나지 않게 한다. */
public final class CropTrades {
	public static final String WANDERING_TRADER = BountifulCore.ID + ":wandering_trader";
	private static final float REPUTATION_DISCOUNT = 0.05F;
	/** 거래 묶음의 이름과 그 안의 거래. {@code #}으로 시작하는 이름은 다른 묶음을 통째로 넣는다. */
	private static final Map<String, List<JsonElement>> TRADES = new HashMap<>();
	/** 주민이 한 번에 얻는 거래. 어느 묶음에서 몇 개를 고를지 정한다. */
	private static final Map<String, JsonObject> SETS = new HashMap<>();

	private CropTrades() {
	}

	static void load() {
		for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
			mod.findPath(mod.getMetadata().getId() + ".trades.json").ifPresent(CropTrades::read);
		}
	}

	private static void read(final Path path) {
		try (Reader reader = Files.newBufferedReader(path)) {
			JsonObject file = JsonParser.parseReader(reader).getAsJsonObject();
			if (file.has("trades")) {
				file.getAsJsonObject("trades").entrySet().forEach(entry -> TRADES.computeIfAbsent(entry.getKey(), name -> new ArrayList<>()).addAll(entry.getValue().getAsJsonArray().asList()));
			}
			if (file.has("sets")) {
				file.getAsJsonObject("sets").entrySet().forEach(entry -> SETS.put(entry.getKey(), entry.getValue().getAsJsonObject()));
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** 농부는 옷차림이 알려 주는 고향의 기후에 맞는 작물을 거래한다. 다른 모드가 더한 옷차림이면 평원 농부처럼 거래한다. */
	public static String farmer(final ResourceLocation clothes, final int level) {
		String home = clothes.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) ? clothes.getPath() : "plains";
		return BountifulCore.ID + ":farmer/" + home + "/" + level;
	}

	/** 묶음에서 정해진 수만큼 겹치지 않게 골라 더한다. */
	public static void addOffers(final MerchantOffers offers, final String set, final RandomSource random) {
		JsonObject chosen = SETS.get(set);
		if (chosen == null) {
			return;
		}
		List<JsonObject> left = candidates(set);
		for (int i = chosen.get("amount").getAsInt(); i > 0 && !left.isEmpty(); i--) {
			offers.add(offer(left.remove(random.nextInt(left.size()))));
		}
	}

	/** 그 묶음에서 고를 수 있는 거래 전부. */
	public static List<JsonObject> candidates(final String set) {
		List<JsonObject> found = new ArrayList<>();
		collect(SETS.get(set).get("trades").getAsString(), found);
		return found;
	}

	private static void collect(final String name, final List<JsonObject> found) {
		for (JsonElement trade : TRADES.getOrDefault(name, List.of())) {
			if (trade.isJsonPrimitive()) {
				collect(trade.getAsString().substring(1), found);
			} else if (isAvailable(trade.getAsJsonObject())) {
				found.add(trade.getAsJsonObject());
			}
		}
	}

	private static boolean isAvailable(final JsonObject trade) {
		return !trade.has("any_mods") || trade.getAsJsonArray("any_mods").asList().stream().anyMatch(mod -> FabricLoader.getInstance().isModLoaded(mod.getAsString()));
	}

	private static MerchantOffer offer(final JsonObject trade) {
		return new MerchantOffer(
			new ItemCost(item(trade, "wants"), trade.get("wants_count").getAsInt()),
			new ItemStack(item(trade, "gives"), trade.get("gives_count").getAsInt()),
			trade.get("max_uses").getAsInt(),
			trade.get("xp").getAsInt(),
			REPUTATION_DISCOUNT
		);
	}

	private static Item item(final JsonObject trade, final String side) {
		return BuiltInRegistries.ITEM.getValue(ResourceLocation.parse(trade.get(side).getAsString()));
	}
}
