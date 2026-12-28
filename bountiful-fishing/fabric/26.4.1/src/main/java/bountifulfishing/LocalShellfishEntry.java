package bountifulfishing;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntry;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** 물 바로 아래의 블록을 캘 때, 그 지형의 바닥에 사는 해산물을 모두 후보로 내는 전리품 항목. 위에 물이 없으면 아무것도 내지 않는다. */
class LocalShellfishEntry extends LootPoolEntryContainer {
	static final MapCodec<LocalShellfishEntry> CODEC = RecordCodecBuilder.mapCodec(i -> commonFields(i).apply(i, LocalShellfishEntry::new));

	private LocalShellfishEntry(final Optional<Holder<LootItemCondition>> condition, final Optional<Holder<LootItemFunction>> modifier) {
		super(condition, modifier);
	}

	@Override
	public MapCodec<LocalShellfishEntry> codec() {
		return CODEC;
	}

	@Override
	protected boolean expandRaw(final LootContext context, final Consumer<LootPoolEntry> output) {
		BlockPos above = BlockPos.containing(context.getOptional(LootContextParams.ORIGIN)).above();
		if (!context.getLevel().getFluidState(above).is(FluidTags.WATER)) {
			return false;
		}
		Terrain.at(context.getLevel(), above).ifPresent(terrain ->
			Fish.in(terrain, Fish.Method.DIG).forEach(fish -> output.accept(new LocalFishEntry.Candidate(fish, fish.rarity().weight))));
		return true;
	}

	static class Builder extends LootPoolEntryContainer.Builder<Builder> {
		@Override
		protected Builder getThis() {
			return this;
		}

		@Override
		public LootPoolEntryContainer build() {
			return new LocalShellfishEntry(this.getCondition(), this.getModifier());
		}
	}
}
