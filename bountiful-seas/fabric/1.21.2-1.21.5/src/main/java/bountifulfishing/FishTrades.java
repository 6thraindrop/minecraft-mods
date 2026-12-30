package bountifulfishing;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

/** 어부의 물고기 거래. 이 버전에는 거래가 데이터 파일이 아니라서 {@code bountiful_seas.trades.json}을 읽는다. 바닐라 거래 목록에 섞지 않고 따로 더해서, 원래 거래가 밀려나지 않게 한다. */
public final class FishTrades {
	private static final float REPUTATION_DISCOUNT = 0.05F;
	private static JsonObject file;

	private FishTrades() {
	}

	static void load() {
		try (Reader reader = Files.newBufferedReader(FabricLoader.getInstance().getModContainer(BountifulFishing.ID).orElseThrow().findPath(BountifulFishing.ID + ".trades.json").orElseThrow())) {
			file = JsonParser.parseReader(reader).getAsJsonObject();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** 그 레벨의 거래를 정해진 수만큼 겹치지 않게 골라 더한다. */
	public static void addOffers(final MerchantOffers offers, final int level, final RandomSource random) {
		JsonObject set = file.getAsJsonObject("sets").getAsJsonObject(BountifulFishing.ID + ":fisherman/" + level);
		if (set == null) {
			return;
		}
		List<JsonElement> left = new ArrayList<>(file.getAsJsonObject("trades").getAsJsonArray(set.get("trades").getAsString()).asList());
		for (int i = set.get("amount").getAsInt(); i > 0 && !left.isEmpty(); i--) {
			offers.add(offer(left.remove(random.nextInt(left.size())).getAsJsonObject()));
		}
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
