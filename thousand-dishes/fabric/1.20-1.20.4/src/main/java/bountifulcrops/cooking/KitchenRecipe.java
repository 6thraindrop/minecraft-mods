package bountifulcrops.cooking;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** 이 모드의 조리법이 게임에 보이는 모양. 게임은 읽고 들고 있기만 하고, 찾는 것은 {@link CookingRecipe}가 한다. */
abstract class KitchenRecipe implements Recipe<Container> {
	/** 1.20.1까지만 조합법이 이름을 스스로 안다. 그 뒤로는 비어 있다. */
	private @Nullable ResourceLocation id;

	/** 파일에서 읽고, 플레이어의 게임으로 보내는 방법. */
	record Kind<T extends KitchenRecipe>(Codec<T> codec, BiConsumer<FriendlyByteBuf, T> writer, Function<FriendlyByteBuf, T> reader) implements RecipeSerializer<T> {
		static <T extends KitchenRecipe> Kind<T> of(final MapCodec<T> codec, final BiConsumer<FriendlyByteBuf, T> writer, final Function<FriendlyByteBuf, T> reader) {
			return new Kind<>(codec.codec(), writer, reader);
		}

		@Override
		public T fromJson(final ResourceLocation id, final JsonObject json) {
			return named(id, this.codec.parse(JsonOps.INSTANCE, json).getOrThrow(false, message -> { }));
		}

		@Override
		public T fromNetwork(final ResourceLocation id, final FriendlyByteBuf buffer) {
			return named(id, this.reader.apply(buffer));
		}

		private static <T extends KitchenRecipe> T named(final ResourceLocation id, final T recipe) {
			((KitchenRecipe)recipe).id = id;
			return recipe;
		}

		/** 1.20.2부터 파일에서 읽는 방법. */
		public Codec<T> method_53736() {
			return this.codec;
		}

		/** 1.20.2부터의 모양. */
		public Recipe<?> method_8122(final FriendlyByteBuf buffer) {
			return this.reader.apply(buffer);
		}

		@Override
		public void toNetwork(final FriendlyByteBuf buffer, final T recipe) {
			this.writer.accept(buffer, recipe);
		}
	}

	static final Kind<CookingRecipe> COOKING = Kind.of(CookingRecipe.CODEC, CookingRecipe::write, CookingRecipe::read);
	/** 게임이 조합법마다 다른 객체를 바라므로 읽을 때마다 새로 만든다. */
	static final Kind<RemovedRecipe> REMOVED = Kind.of(MapCodec.unit(RemovedRecipe::new), (buffer, recipe) -> { }, buffer -> new RemovedRecipe());

	@Override
	public ResourceLocation getId() {
		return this.id;
	}

	@Override
	public boolean matches(final Container input, final Level level) {
		return false;
	}

	@Override
	public ItemStack assemble(final Container input, final RegistryAccess registries) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean canCraftInDimensions(final int width, final int height) {
		return false;
	}

	@Override
	public ItemStack getResultItem(final RegistryAccess registries) {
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
}
