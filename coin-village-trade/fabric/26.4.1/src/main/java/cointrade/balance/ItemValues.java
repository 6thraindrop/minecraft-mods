package cointrade.balance;

import com.google.gson.JsonElement;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import cointrade.Coin;
import cointrade.CoinVillageTrade;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

/**
 * 아이템마다 정한 가치. {@code data/<이름공간>/coin_village_trade/item_values/*.json}에서 읽으므로
 * 다른 모드나 데이터팩이 자기 아이템의 가치를 더하거나 이 모드의 값을 바꿀 수 있다. {@code /reload}로 다시 읽는다.
 * 잘못 적은 항목은 로그에 알리고 그 항목만 쓰지 않는다.
 */
public final class ItemValues {
	private static final Logger LOGGER = LogUtils.getLogger();
	/** 거래에 적을 수 있는 가장 큰 개수. 넘으면 그 주민의 거래 목록을 저장할 수 없다. */
	private static final Codec<Integer> COUNT = ExtraCodecs.intRange(1, Item.ABSOLUTE_MAX_STACK_SIZE);
	private static final Codec<Integer> PRICE = ExtraCodecs.intRange(1, CoinOffer.MOST);
	/** 에메랄드 1개짜리 거래가 가장 비싼 값이 되는 배수까지. */
	private static final Codec<Integer> MULTIPLIER = ExtraCodecs.intRange(1, CoinOffer.MOST / Coin.SILVER.value);

	/**
	 * 아이템 {@code count}개의 값이 동화 {@code price}개라는 뜻이고, 거래는 이 묶음 단위로 한다.
	 *
	 * @param per 원래 거래의 물건 몇 개를 한 묶음으로 볼지. 적지 않으면 {@code count}다.
	 * @param emeralds 원래 값이 에메랄드 이만큼인 거래에만 쓴다. 같은 물건을 파는 상인마다 값을 다르게 할 때 적는다.
	 */
	public record Bundle(int count, int price, Optional<Integer> per, Optional<Integer> emeralds, boolean noDiscount) {
		static final Codec<Bundle> CODEC = RecordCodecBuilder.create(i -> i.group(
			COUNT.fieldOf("count").forGetter(Bundle::count),
			PRICE.fieldOf("price").forGetter(Bundle::price),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("per").forGetter(Bundle::per),
			ExtraCodecs.POSITIVE_INT.optionalFieldOf("emeralds").forGetter(Bundle::emeralds),
			Codec.BOOL.optionalFieldOf("no_discount", false).forGetter(Bundle::noDiscount)
		).apply(i, Bundle::new));

		int size() {
			return this.per.orElse(this.count);
		}

		/** 물건 하나의 값(동화). */
		public double each() {
			return (double)this.price / this.count;
		}
	}

	/**
	 * @param sell 주민에게 팔 때 받는 값
	 * @param buy 주민에게 살 때 내는 값
	 * @param process 재료를 주고 이 물건으로 바꿀 때 내는 값
	 * @param multiplier 마법처럼 거래마다 다른 원래 값에 곱하는 수
	 * @param enchantedMultiplier 마법이 부여된 것에만 곱하는 수
	 */
	private record Value(List<Bundle> sell, List<Bundle> buy, Optional<Bundle> process, Optional<Integer> multiplier, Optional<Integer> enchantedMultiplier) {
		private static final Codec<List<Bundle>> BUNDLES = ExtraCodecs.compactListCodec(Bundle.CODEC);
		static final Codec<Value> CODEC = RecordCodecBuilder.create(i -> i.group(
			BUNDLES.optionalFieldOf("sell", List.of()).forGetter(Value::sell),
			BUNDLES.optionalFieldOf("buy", List.of()).forGetter(Value::buy),
			Bundle.CODEC.optionalFieldOf("process").forGetter(Value::process),
			MULTIPLIER.optionalFieldOf("multiplier").forGetter(Value::multiplier),
			MULTIPLIER.optionalFieldOf("enchanted_multiplier").forGetter(Value::enchantedMultiplier)
		).apply(i, Value::new));

		/** 이 값에 적지 않은 것만 {@code old}에서 가져온다. */
		Value over(final Value old) {
			return new Value(
				this.sell.isEmpty() ? old.sell : this.sell,
				this.buy.isEmpty() ? old.buy : this.buy,
				this.process.or(old::process),
				this.multiplier.or(old::multiplier),
				this.enchantedMultiplier.or(old::enchantedMultiplier)
			);
		}
	}

	/** 한 항목이 잘못되어도 나머지를 쓰도록, 항목은 {@link #read}에서 하나씩 읽는다. */
	private static final Codec<Map<String, JsonElement>> FILE = Codec.unboundedMap(Codec.STRING, ExtraCodecs.JSON).fieldOf("values").codec();
	private static ItemValues current = new ItemValues(Map.of());

	private final Map<Identifier, Value> items = new HashMap<>();
	private final List<Map.Entry<TagKey<Item>, Value>> tags = new ArrayList<>();
	/** 한 칸에 놓을 수 없는 묶음을 이미 알린 아이템. */
	private final Set<Item> reported = ConcurrentHashMap.newKeySet();

	/** 이 모드의 값을 먼저, 다른 이름공간의 값을 나중에 넣어 다른 모드가 고칠 수 있게 한다. */
	private ItemValues(final Map<Identifier, Map<String, JsonElement>> files) {
		Map<Identifier, Value> byTag = new LinkedHashMap<>();
		files.entrySet().stream()
			.sorted(Comparator.comparing((Map.Entry<Identifier, Map<String, JsonElement>> file) -> !file.getKey().getNamespace().equals(CoinVillageTrade.ID)).thenComparing(Map.Entry::getKey))
			.forEach(file -> file.getValue().forEach((name, json) -> read(file.getKey(), name, json).ifPresent(value -> {
				boolean tag = name.startsWith("#");
				Identifier id = Identifier.tryParse(tag ? name.substring(1) : name);
				if (id != null) {
					(tag ? byTag : this.items).merge(id, value, (old, added) -> added.over(old));
				}
			})));
		byTag.forEach((id, value) -> this.tags.addFirst(Map.entry(TagKey.create(Registries.ITEM, id), value)));
	}

	/** 일부만 맞는 항목도 통째로 버린다. 사는 값과 파는 값 가운데 하나만 남으면 뜻하지 않은 값이 된다. */
	private static Optional<Value> read(final Identifier file, final String name, final JsonElement json) {
		return Value.CODEC.parse(JsonOps.INSTANCE, json)
			.ifError(error -> LOGGER.error("Skipping item value '{}' in {}: {}", name, file, error.message()))
			.result();
	}

	public static void init() {
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(CoinVillageTrade.id("item_values"), new Loader());
	}

	/** 지금 쓰는 가치. 데이터를 다시 읽으면 다른 객체가 된다. */
	public static ItemValues current() {
		return current;
	}

	public Optional<Bundle> sell(final ItemStack stack, final int count, final int emeralds) {
		return this.find(stack, value -> this.choose(value.sell, stack, count, emeralds));
	}

	public Optional<Bundle> buy(final ItemStack stack, final int count, final int emeralds) {
		return this.find(stack, value -> this.choose(value.buy, stack, count, emeralds));
	}

	public Optional<Bundle> process(final ItemStack stack) {
		return this.find(stack, Value::process);
	}

	public Optional<Integer> multiplier(final ItemStack stack) {
		return this.find(stack, Value::multiplier);
	}

	public Optional<Integer> enchantedMultiplier(final ItemStack stack) {
		return this.find(stack, Value::enchantedMultiplier);
	}

	/** 아이템에 직접 정한 것이 태그로 정한 것보다 앞선다. */
	private <T> Optional<T> find(final ItemStack stack, final Function<Value, Optional<T>> part) {
		Value own = this.items.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
		Optional<T> found = own == null ? Optional.empty() : part.apply(own);
		return found.isPresent() ? found : this.tags.stream().filter(tag -> stack.is(tag.getKey())).map(tag -> part.apply(tag.getValue())).flatMap(Optional::stream).findFirst();
	}

	/** 원래 값이 맞는 묶음을 먼저, 그다음에는 거래 개수를 넘지 않는 가장 큰 묶음을 고른다. */
	private Optional<Bundle> choose(final List<Bundle> bundles, final ItemStack stack, final int count, final int emeralds) {
		return bundles.stream()
			.filter(bundle -> this.fits(bundle, stack))
			.filter(bundle -> bundle.emeralds.isEmpty() || bundle.emeralds.get() == emeralds)
			.max(Comparator.comparing((Bundle bundle) -> bundle.emeralds.isPresent())
				.thenComparing(bundle -> bundle.size() <= count)
				.thenComparing(bundle -> bundle.size() <= count ? bundle.size() : -bundle.size()));
	}

	/** 한 칸에 놓을 수 있는 묶음인지. 아이템마다 겹치는 개수는 파일을 읽을 때 아직 알 수 없어서 값을 찾을 때 본다. */
	private boolean fits(final Bundle bundle, final ItemStack stack) {
		boolean fits = bundle.count <= stack.getMaxStackSize();
		if (!fits && this.reported.add(stack.getItem())) {
			LOGGER.error(
				"Ignoring item value of {}: count {} is more than its stack size {}", BuiltInRegistries.ITEM.getKey(stack.getItem()), bundle.count, stack.getMaxStackSize()
			);
		}

		return fits;
	}

	private static final class Loader extends SimpleJsonResourceReloadListener<Map<String, JsonElement>> {
		private Loader() {
			super(FILE, FileToIdConverter.json(CoinVillageTrade.ID + "/item_values"));
		}

		@Override
		protected void apply(final Map<Identifier, Map<String, JsonElement>> files, final ResourceManager manager, final ProfilerFiller profiler) {
			current = new ItemValues(files);
		}
	}
}
