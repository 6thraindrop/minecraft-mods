package bountifulcrops.cooking;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 조리법의 재료 하나. 게임의 Ingredient는 버전마다 적는 형식과 쓰는 방법이 달라서 따로 둔다. 데이터에는 어느 버전이든 26.x처럼 적는다.
 *
 * @param tag 비어 있으면 {@code items} 가운데 하나다
 */
public record Material(Optional<TagKey<Item>> tag, List<Item> items) {
	private static final Codec<Material> ONE = Codec.STRING.comapFlatMap(Material::parse, Material::toString);
	public static final Codec<Material> CODEC = Codec.either(ONE, ONE.listOf()).xmap(
		either -> either.map(one -> one, Material::anyOf), material -> material.tag.isPresent() || material.items.size() == 1 ? Either.left(material) : Either.right(material.items.stream().map(Material::of).toList())
	);

	private static DataResult<Material> parse(final String text) {
		ResourceLocation id = ResourceLocation.tryParse(text.startsWith("#") ? text.substring(1) : text);
		if (id == null) {
			return DataResult.error(() -> "잘못된 재료: " + text);
		}
		if (text.startsWith("#")) {
			return DataResult.success(new Material(Optional.of(TagKey.create(Registries.ITEM, id)), List.of()));
		}
		return BuiltInRegistries.ITEM.getOptional(id).map(item -> DataResult.success(of(item))).orElseGet(() -> DataResult.error(() -> "없는 재료: " + text));
	}

	private static Material of(final Item item) {
		return new Material(Optional.empty(), List.of(item));
	}

	private static Material anyOf(final List<Material> choices) {
		return new Material(Optional.empty(), choices.stream().flatMap(choice -> choice.items.stream()).toList());
	}

	/** 이 재료가 되는 아이템들. */
	public Stream<Item> all() {
		return this.tag.map(which -> StreamSupport.stream(BuiltInRegistries.ITEM.getTagOrEmpty(which).spliterator(), false).map(Holder::value)).orElseGet(this.items::stream);
	}

	public boolean test(final ItemStack stack) {
		return !stack.isEmpty() && this.tag.map(stack::is).orElseGet(() -> this.items.contains(stack.getItem()));
	}

	void write(final FriendlyByteBuf buffer) {
		buffer.writeUtf(this.tag.map(which -> which.location().toString()).orElse(""));
		buffer.writeVarInt(this.items.size());
		this.items.forEach(item -> buffer.writeVarInt(BuiltInRegistries.ITEM.getId(item)));
	}

	static Material read(final FriendlyByteBuf buffer) {
		String tag = buffer.readUtf();
		List<Item> items = new ArrayList<>();
		for (int left = buffer.readVarInt(); left > 0; left--) {
			items.add(BuiltInRegistries.ITEM.byId(buffer.readVarInt()));
		}
		return new Material(tag.isEmpty() ? Optional.empty() : Optional.of(TagKey.create(Registries.ITEM, ResourceLocation.tryParse(tag))), List.copyOf(items));
	}

	@Override
	public String toString() {
		return this.tag.map(which -> "#" + which.location()).orElseGet(() -> this.items.size() == 1 ? BuiltInRegistries.ITEM.getKey(this.items.get(0)).toString() : this.items.toString());
	}
}
