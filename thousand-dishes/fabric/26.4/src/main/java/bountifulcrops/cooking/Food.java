package bountifulcrops.cooking;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

/**
 * 요리.csv의 중간 재료나 요리 하나.
 *
 * @param needs 만드는 데 필요한 모드. 만들어 쓰는 재료에 필요한 모드까지 들어 있고, 안쪽 목록마다 하나는 있어야 한다
 * @param country 어느 나라 요리인지. 정하기 애매하면 비어 있다
 * @param grade 중간 재료는 등급이 없다
 * @param nutrition 0이면 먹을 수 없는 중간 재료
 */
public record Food(
	String id, List<List<String>> needs, Optional<String> country, Optional<Grade> grade, int nutrition, float saturation, boolean drink, Optional<Holder<MobEffect>> effect, int seconds, Optional<Alcohol> alcohol
) {
	private static final Codec<Food> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.STRING.fieldOf("id").forGetter(Food::id),
		Codec.STRING.listOf().listOf().fieldOf("needs").forGetter(Food::needs),
		Codec.STRING.optionalFieldOf("country").forGetter(Food::country),
		Grade.CODEC.optionalFieldOf("grade").forGetter(Food::grade),
		Codec.INT.optionalFieldOf("nutrition", 0).forGetter(Food::nutrition),
		Codec.FLOAT.optionalFieldOf("saturation", 0.0F).forGetter(Food::saturation),
		Codec.BOOL.optionalFieldOf("drink", false).forGetter(Food::drink),
		BuiltInRegistries.MOB_EFFECT.holderByNameCodec().optionalFieldOf("effect").forGetter(Food::effect),
		Codec.INT.optionalFieldOf("seconds", 0).forGetter(Food::seconds),
		Alcohol.CODEC.optionalFieldOf("alcohol").forGetter(Food::alcohol)
	).apply(i, Food::new));

	/** 요리책에 나오는 차례대로 적은 나라들. */
	public static final List<String> COUNTRIES = loadList("countries", Codec.STRING);

	static List<Food> loadAll() {
		return loadList("foods", CODEC);
	}

	/** tools/cooking.py가 모드 파일 안에 넣어 둔 목록. */
	static <T> List<T> loadList(final String name, final Codec<T> codec) {
		String file = "/" + BountifulCooking.ID + "." + name + ".json";
		try (
			InputStream stream = Objects.requireNonNull(Food.class.getResourceAsStream(file), file);
			Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)
		) {
			JsonElement json = JsonParser.parseReader(reader);
			return codec.listOf().parse(JsonOps.INSTANCE, json).getOrThrow();
		} catch (IOException error) {
			throw new UncheckedIOException(error);
		}
	}

	/** 먹거나 마시는 요리인지. 아니면 중간 재료다. */
	public boolean isDish() {
		return this.nutrition > 0;
	}

	/** 깔린 모드의 재료로 만들 수 있는지. 만들 수 없으면 목록에도 나오지 않고 요리사도 다루지 않는다. */
	public boolean isAvailable() {
		return this.needs.stream().allMatch(anyOf -> anyOf.stream().anyMatch(FabricLoader.getInstance()::isModLoaded));
	}

	Item.Properties properties() {
		Item.Properties properties = new Item.Properties();
		if (!this.isDish()) {
			return properties;
		}
		FoodProperties.Builder food = new FoodProperties.Builder().nutrition(this.nutrition).saturationModifier(this.saturation);
		Consumable.Builder consumable = this.drink ? Consumables.defaultDrink() : Consumables.defaultFood();
		List<Component> tooltip = new ArrayList<>();
		this.effect.ifPresent(kind -> {
			// 황금 사과처럼 배가 불러도 효과를 얻으려고 먹을 수 있다
			food.alwaysEdible();
			consumable.onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(kind, this.seconds * 20)));
			tooltip.add(line("effect", ChatFormatting.BLUE, Component.translatable(kind.value().getDescriptionId()), this.seconds));
		});
		this.alcohol.ifPresent(strength -> {
			consumable.onConsume(new Alcohol.DrinkEffect(strength));
			tooltip.add(line(strength.getSerializedName(), ChatFormatting.GRAY, strength.chance));
		});
		if (!tooltip.isEmpty()) {
			properties.component(DataComponents.LORE, new ItemLore(List.copyOf(tooltip)));
		}
		return properties.food(food.build(), consumable.build());
	}

	private static MutableComponent line(final String key, final ChatFormatting color, final Object... values) {
		return Component.translatable("tooltip." + BountifulCooking.ID + "." + key, values).withStyle(style -> style.withColor(color).withItalic(false));
	}
}
