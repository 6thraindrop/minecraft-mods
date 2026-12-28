package bountifulcrops.cooking;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/** 없앤 바닐라 조합법의 자리. 발전 과제가 그 이름을 찾지 못하면 월드가 켜지지 않으므로, 아무것도 만들지 않는 것으로 덮는다. */
class RemovedRecipe extends CustomRecipe {
	/** 게임이 조합법마다 다른 객체를 바라므로 읽을 때마다 새로 만든다. */
	static final RecipeSerializer<RemovedRecipe> SERIALIZER = new RecipeSerializer<>(
		MapCodec.<RemovedRecipe>unit(RemovedRecipe::new), StreamCodec.of((buffer, recipe) -> { }, buffer -> new RemovedRecipe())
	);

	@Override
	public boolean matches(final CraftingInput input, final Level level) {
		return false;
	}

	@Override
	public ItemStack assemble(final CraftingInput input) {
		return ItemStack.EMPTY;
	}

	@Override
	public RecipeSerializer<RemovedRecipe> getSerializer() {
		return SERIALIZER;
	}
}
