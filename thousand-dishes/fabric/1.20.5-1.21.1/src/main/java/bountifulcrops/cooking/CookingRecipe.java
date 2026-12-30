package bountifulcrops.cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/** 도구 하나로 재료를 1개씩 써서 만드는 조리법. 재료의 순서는 상관없다. */
public final class CookingRecipe extends KitchenRecipe {
	public static final int MAX_INGREDIENTS = 5;
	private static final Codec<ItemStack> RESULT = RecordCodecBuilder.create(i -> i.group(
		BuiltInRegistries.ITEM.byNameCodec().fieldOf("id").forGetter(ItemStack::getItem),
		Codec.INT.optionalFieldOf("count", 1).forGetter(ItemStack::getCount)
	).apply(i, ItemStack::new));
	static final MapCodec<CookingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		Tool.CODEC.fieldOf("tool").forGetter(CookingRecipe::tool),
		Material.CODEC.listOf().fieldOf("ingredients").forGetter(CookingRecipe::ingredients),
		Codec.intRange(0, Short.MAX_VALUE).fieldOf("time").forGetter(CookingRecipe::time),
		Codec.BOOL.optionalFieldOf("by_hand", false).forGetter(CookingRecipe::byHand),
		RESULT.fieldOf("result").forGetter(CookingRecipe::result)
	).apply(i, CookingRecipe::new));
	private final Tool tool;
	private final List<Material> ingredients;
	private final int time;
	private final boolean byHand;
	private final ItemStack result;

	/**
	 * @param time 걸리는 틱. 도마는 칼질 수가 정해져 있어 쓰지 않는다
	 * @param byHand 도마에서 칼 없이 빈손으로도 만드는지
	 */
	private CookingRecipe(final Tool tool, final List<Material> ingredients, final int time, final boolean byHand, final ItemStack result) {
		if (ingredients.isEmpty() || ingredients.size() > MAX_INGREDIENTS) {
			throw new IllegalArgumentException("재료는 1~" + MAX_INGREDIENTS + "가지여야 한다: " + ingredients);
		}
		this.tool = tool;
		this.ingredients = List.copyOf(ingredients);
		this.time = time;
		this.byHand = byHand;
		this.result = result;
	}

	public Tool tool() {
		return this.tool;
	}

	public List<Material> ingredients() {
		return this.ingredients;
	}

	public int time() {
		return this.time;
	}

	public boolean byHand() {
		return this.byHand;
	}

	/** 새로 만든 결과. 마음대로 바꿔도 된다. */
	public ItemStack result() {
		return this.result.copy();
	}

	static void write(final FriendlyByteBuf buffer, final CookingRecipe recipe) {
		buffer.writeVarInt(recipe.tool.ordinal());
		buffer.writeVarInt(recipe.ingredients.size());
		recipe.ingredients.forEach(ingredient -> ingredient.write(buffer));
		buffer.writeVarInt(recipe.time);
		buffer.writeVarInt(recipe.byHand ? 1 : 0);
		buffer.writeVarInt(BuiltInRegistries.ITEM.getId(recipe.result.getItem()));
		buffer.writeVarInt(recipe.result.getCount());
	}

	static CookingRecipe read(final FriendlyByteBuf buffer) {
		Tool tool = Tool.values()[buffer.readVarInt()];
		List<Material> ingredients = new ArrayList<>();
		for (int left = buffer.readVarInt(); left > 0; left--) {
			ingredients.add(Material.read(buffer));
		}
		return new CookingRecipe(tool, ingredients, buffer.readVarInt(), buffer.readVarInt() != 0, new ItemStack(BuiltInRegistries.ITEM.byId(buffer.readVarInt()), buffer.readVarInt()));
	}

	/** 조리법과 그 이름. */
	public record Named(ResourceLocation id, CookingRecipe recipe) {
	}

	/** 도구와 거기에 넣은 서로 다른 재료들. */
	public record Input(Tool tool, List<ItemStack> items) {
		/** 빈칸을 빼고, 여러 칸에 나누어 넣은 같은 재료는 하나로 본다. */
		static Input of(final Tool tool, final List<ItemStack> slots) {
			List<ItemStack> items = new ArrayList<>();
			for (ItemStack stack : slots) {
				if (!stack.isEmpty() && items.stream().noneMatch(item -> ItemStack.isSameItemSameComponents(item, stack))) {
					items.add(stack);
				}
			}
			return new Input(tool, items);
		}

		boolean isEmpty() {
			return this.items.isEmpty();
		}
	}

	/** 마지막으로 본 조리법들. 데이터를 다시 읽으면 게임이 관리자를 새로 만든다. */
	private static Object manager;
	private static Map<ResourceLocation, CookingRecipe> recipes = Map.of();

	static synchronized Map<ResourceLocation, CookingRecipe> all(final ServerLevel level) {
		if (manager != Game.recipeManager(level)) {
			recipes = Game.recipes(level);
			manager = Game.recipeManager(level);
		}
		return recipes;
	}

	static Optional<Named> find(final ServerLevel level, final Input input) {
		return input.isEmpty() ? Optional.empty() : all(level).entrySet().stream().filter(entry -> entry.getValue().matches(input)).findFirst().map(entry -> new Named(entry.getKey(), entry.getValue()));
	}

	public boolean matches(final Input input) {
		return input.tool == this.tool && input.items.size() == this.ingredients.size() && this.choose(input.items).isPresent();
	}

	/**
	 * 재료마다 쓸 아이템을 재료의 순서대로 고른다. 재료끼리는 서로 다른 아이템이어야 한다.
	 *
	 * @param items 서로 다른 아이템들. 앞의 것부터 고른다
	 * @return 모자라는 재료가 있으면 비어 있다
	 */
	public Optional<List<ItemStack>> choose(final List<ItemStack> items) {
		int[] chosen = new int[this.ingredients.size()];
		return this.choose(items, 0, new boolean[items.size()], chosen) ? Optional.of(IntStream.of(chosen).mapToObj(items::get).toList()) : Optional.empty();
	}

	/** 재료가 많아야 5개라 차례로 맞춰 본다. */
	private boolean choose(final List<ItemStack> items, final int index, final boolean[] used, final int[] chosen) {
		if (index == chosen.length) {
			return true;
		}
		for (int i = 0; i < used.length; i++) {
			if (!used[i] && this.ingredients.get(index).test(items.get(i))) {
				used[i] = true;
				chosen[index] = i;
				if (this.choose(items, index + 1, used, chosen)) {
					return true;
				}
				used[i] = false;
			}
		}
		return false;
	}
}
