package bountifulfishing;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.Validatable;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntries;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntry;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.phys.Vec3;

/** 찌가 있는 지형에 사는 물고기를 모두 후보로 내는 전리품 항목. 지형이 없는 네더와 엔드에서는 {@code elsewhere}를 낸다. */
class LocalFishEntry extends LootPoolEntryContainer {
	static final MapCodec<LocalFishEntry> CODEC = RecordCodecBuilder.mapCodec(
		i -> i.group(LootPoolEntries.CODEC.listOf().optionalFieldOf("elsewhere", List.of()).forGetter(e -> e.elsewhere))
			.and(commonFields(i))
			.apply(i, LocalFishEntry::new)
	);

	private final List<LootPoolEntryContainer> elsewhere;

	private LocalFishEntry(
		final List<LootPoolEntryContainer> elsewhere, final Optional<Holder<LootItemCondition>> condition, final Optional<Holder<LootItemFunction>> modifier
	) {
		super(condition, modifier);
		this.elsewhere = elsewhere;
	}

	@Override
	public MapCodec<LocalFishEntry> codec() {
		return CODEC;
	}

	@Override
	public void validate(final ValidationContext output) {
		super.validate(output);
		Validatable.validate(output, "elsewhere", this.elsewhere);
	}

	@Override
	protected boolean expandRaw(final LootContext context, final Consumer<LootPoolEntry> output) {
		Vec3 hook = context.getOptional(LootContextParams.ORIGIN);
		Optional<Terrain> terrain = Terrain.at(context.getLevel(), BlockPos.containing(hook));
		if (terrain.isPresent()) {
			ItemInstance rod = context.getOptional(LootContextParams.TOOL);
			Bait bait = context.getOptional(LootContextParams.THIS_ENTITY) instanceof FishingHook bobber && bobber.getPlayerOwner() != null
				? Bait.of(Bait.stackBeside(bobber.getPlayerOwner(), rod))
				: null;
			int rareBonus = BetterRodItem.rareBonus(rod);
			Fish.in(terrain.get(), Fish.Method.ROD).forEach(fish -> output.accept(new Candidate(fish, fish.weight(bait, rareBonus))));
		} else {
			this.elsewhere.forEach(entry -> entry.expand(context, output));
		}
		return true;
	}

	record Candidate(Fish fish, int weight) implements LootPoolEntry {
		@Override
		public int getWeight(final float luck) {
			return this.weight;
		}

		@Override
		public void createItemStack(final Consumer<ItemStack> output, final LootContext context) {
			output.accept(new ItemStack(this.fish.item()));
		}
	}
}
