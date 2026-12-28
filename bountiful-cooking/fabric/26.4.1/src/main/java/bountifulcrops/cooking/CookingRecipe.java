package bountifulcrops.cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * 도구 하나로 재료를 1개씩 써서 만드는 조리법. 재료의 순서는 상관없다.
 *
 * @param time 걸리는 틱. 도마는 칼질 수가 정해져 있어 쓰지 않는다
 * @param byHand 도마에서 칼 없이 빈손으로도 만드는지
 */
public record CookingRecipe(Tool tool, List<Ingredient> ingredients, int time, boolean byHand, ItemStackTemplate result) implements Recipe<CookingRecipe.Input> {
	public static final int MAX_INGREDIENTS = 5;
	public static final RecipeSerializer<CookingRecipe> SERIALIZER = new RecipeSerializer<>(
		RecordCodecBuilder.mapCodec(i -> i.group(
			Tool.CODEC.fieldOf("tool").forGetter(CookingRecipe::tool),
			Ingredient.CODEC.listOf(1, MAX_INGREDIENTS).fieldOf("ingredients").forGetter(CookingRecipe::ingredients),
			Codec.intRange(0, Short.MAX_VALUE).fieldOf("time").forGetter(CookingRecipe::time),
			Codec.BOOL.optionalFieldOf("by_hand", false).forGetter(CookingRecipe::byHand),
			ItemStackTemplate.CODEC.fieldOf("result").forGetter(CookingRecipe::result)
		).apply(i, CookingRecipe::new)),
		StreamCodec.composite(
			Tool.STREAM_CODEC, CookingRecipe::tool,
			Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), CookingRecipe::ingredients,
			ByteBufCodecs.VAR_INT, CookingRecipe::time,
			ByteBufCodecs.BOOL, CookingRecipe::byHand,
			ItemStackTemplate.STREAM_CODEC, CookingRecipe::result,
			CookingRecipe::new
		)
	);

	/** 도구와 거기에 넣은 서로 다른 재료들. */
	public record Input(Tool tool, List<ItemStack> items) implements RecipeInput {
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

		@Override
		public ItemStack getItem(final int index) {
			return this.items.get(index);
		}

		@Override
		public int size() {
			return this.items.size();
		}
	}

	static Optional<RecipeHolder<CookingRecipe>> find(final ServerLevel level, final Input input) {
		return input.isEmpty() ? Optional.empty() : level.recipeAccess().getRecipeFor(BountifulCooking.COOKING, input, level);
	}

	@Override
	public boolean matches(final Input input, final Level level) {
		return input.tool == this.tool && input.size() == this.ingredients.size() && this.choose(input.items).isPresent();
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

	@Override
	public ItemStack assemble(final Input input) {
		return this.result.create();
	}

	/** 조합법 책에는 나오지 않는다. 요리책은 따로 만든다. */
	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public boolean showNotification() {
		return false;
	}

	@Override
	public String group() {
		return "";
	}

	@Override
	public RecipeSerializer<CookingRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public RecipeType<CookingRecipe> getType() {
		return BountifulCooking.COOKING;
	}

	@Override
	public PlacementInfo placementInfo() {
		return PlacementInfo.NOT_PLACEABLE;
	}

	@Override
	public RecipeBookCategory recipeBookCategory() {
		return RecipeBookCategories.CAMPFIRE;
	}
}
