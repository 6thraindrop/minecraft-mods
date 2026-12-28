package bountifulfishing;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.Item;
import org.jspecify.annotations.Nullable;

/** 잡히는 것 하나. {@code shoals}는 떼로 다녀서 뜰채와 그물에 걸린다는 뜻이고, {@code favorite}은 낚싯대로 잡는 것에만 있고, 바닐라 물고기의 {@code cooked}는 여기에 없다. 목록은 tools/generate.py가 물고기.csv로 만든다. */
public record Fish(Item item, List<Terrain> terrains, Rarity rarity, Method method, boolean shoals, @Nullable Bait favorite, @Nullable Item cooked) {
	/** 바닐라 물고기 4종과 해산물도 들어 있다. */
	public static final List<Fish> ALL = load();

	public enum Rarity {
		COMMON(12), USUAL(5), RARE(1);

		public final int weight;

		Rarity(final int weight) {
			this.weight = weight;
		}
	}

	/** 잡는 방법. 떼로 다니는 것은 이 방법과 상관없이 뜰채와 그물로도 잡고, NET은 그것으로만 잡는다. */
	public enum Method {
		ROD, TRAP, DIG, NET
	}

	static void init() {
	}

	/** 이 미끼({@code null}이면 없음)와 낚싯대로 낚을 때 나오는 비율. */
	int weight(final @Nullable Bait bait, final int rareBonus) {
		return this.rarity.weight * (this.rarity == Rarity.RARE ? rareBonus : 1) * (bait != null && this.favorite == bait ? Bait.BONUS : 1);
	}

	/** 이 지형에서 이 방법으로 잡는 것. */
	public static List<Fish> in(final Terrain terrain, final Method method) {
		return ALL.stream().filter(fish -> fish.method == method && fish.terrains.contains(terrain)).toList();
	}

	/** 귀함에 따라 하나를 고른다. */
	static Fish pick(final List<Fish> candidates, final RandomSource random) {
		int index = random.nextInt(candidates.stream().mapToInt(fish -> fish.rarity.weight).sum());
		for (Fish fish : candidates) {
			index -= fish.rarity.weight;
			if (index < 0) {
				return fish;
			}
		}
		throw new IllegalStateException();
	}

	private static List<Fish> load() {
		List<Fish> all = new ArrayList<>();
		for (JsonElement element : BountifulFishing.readList("fish")) {
			JsonObject fish = element.getAsJsonObject();
			Identifier id = Identifier.parse(fish.get("id").getAsString());
			boolean ours = id.getNamespace().equals(BountifulFishing.ID);
			all.add(
				new Fish(
					ours ? BountifulFishing.registerItem(id, Item::new, new Item.Properties().food(Foods.COD)) : BuiltInRegistries.ITEM.getValue(id),
					Terrain.list(fish.getAsJsonArray("terrains")),
					Rarity.valueOf(upper(fish.get("rarity"))),
					Method.valueOf(upper(fish.get("caught"))),
					fish.has("shoals"),
					fish.has("bait") ? Bait.valueOf(upper(fish.get("bait"))) : null,
					ours ? cooked(id.withPrefix(fish.has("dried") ? "dried_" : "cooked_"), fish.get("cooked").getAsInt()) : null
				)
			);
		}
		return List.copyOf(all);
	}

	static String upper(final JsonElement name) {
		return name.getAsString().toUpperCase(Locale.ROOT);
	}

	/** 익히거나 말린 것. 포만감은 바닐라의 익힌 대구와 연어처럼 배고픔을 많이 채울수록 높다. */
	private static Item cooked(final Identifier id, final int nutrition) {
		FoodProperties food = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(nutrition < 6 ? 0.6F : 0.8F).build();
		return BountifulFishing.registerItem(id, Item::new, new Item.Properties().food(food));
	}
}
