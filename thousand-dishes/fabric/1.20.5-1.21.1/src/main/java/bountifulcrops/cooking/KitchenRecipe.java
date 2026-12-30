package bountifulcrops.cooking;

import com.mojang.serialization.MapCodec;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** 이 모드의 조리법이 게임에 보이는 모양. 게임은 읽고 들고 있기만 하고, 찾는 것은 {@link CookingRecipe}가 한다. */
abstract class KitchenRecipe implements Recipe<RecipeInput> {
	/** 파일에서 읽고, 플레이어의 게임으로 보내는 방법. */
	record Kind<T extends KitchenRecipe>(MapCodec<T> codec, StreamCodec<RegistryFriendlyByteBuf, T> streamCodec) implements RecipeSerializer<T> {
		static <T extends KitchenRecipe> Kind<T> of(final MapCodec<T> codec, final BiConsumer<FriendlyByteBuf, T> writer, final Function<FriendlyByteBuf, T> reader) {
			return new Kind<>(codec, StreamCodec.of(writer::accept, reader::apply));
		}
	}

	static final Kind<CookingRecipe> COOKING = Kind.of(CookingRecipe.CODEC, CookingRecipe::write, CookingRecipe::read);
	/** 게임이 조합법마다 다른 객체를 바라므로 읽을 때마다 새로 만든다. */
	static final Kind<RemovedRecipe> REMOVED = Kind.of(MapCodec.unit(RemovedRecipe::new), (buffer, recipe) -> { }, buffer -> new RemovedRecipe());

	@Override
	public boolean matches(final RecipeInput input, final Level level) {
		return false;
	}

	@Override
	public ItemStack assemble(final RecipeInput input, final HolderLookup.Provider registries) {
		return ItemStack.EMPTY;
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
	public RecipeSerializer<?> getSerializer() {
		return this instanceof CookingRecipe ? COOKING : REMOVED;
	}

	@Override
	public RecipeType<?> getType() {
		return BountifulCooking.COOKING;
	}

	@Override
	public boolean canCraftInDimensions(final int width, final int height) {
		return false;
	}

	@Override
	public ItemStack getResultItem(final HolderLookup.Provider registries) {
		return ItemStack.EMPTY;
	}

	/** 1.20.6까지의 모양. */
	public boolean method_8115(final Container input, final Level level) {
		return false;
	}

	/** 1.20.6까지의 모양. */
	public ItemStack method_8116(final Container input, final HolderLookup.Provider registries) {
		return ItemStack.EMPTY;
	}
}
