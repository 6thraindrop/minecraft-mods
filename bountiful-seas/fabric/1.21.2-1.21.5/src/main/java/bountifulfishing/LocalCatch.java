package bountifulfishing;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** 전리품 표의 {@code minecraft:dynamic} 항목에서 나오는, 그 지형에 사는 것. 전리품의 종류를 새로 만드는 방법은 버전마다 달라서 어느 버전에나 있는 이 항목을 쓴다. */
public final class LocalCatch {
	/** 찌가 있는 지형에 사는 물고기. */
	private static final ResourceLocation FISH = BountifulFishing.id("local_fish");
	/** 물 바로 아래의 블록을 캘 때, 그 지형의 바닥에 사는 해산물. */
	static final ResourceLocation SHELLFISH = BountifulFishing.id("local_shellfish");
	/** 지형이 없는 네더와 엔드에서 낚이는 것. 바닐라의 비율 그대로다. */
	private static final Map<Item, Integer> ELSEWHERE = Map.of(Items.COD, 60, Items.SALMON, 25, Items.TROPICAL_FISH, 2, Items.PUFFERFISH, 13);

	private LocalCatch() {
	}

	/** {@code entry}라는 항목에서 나올 것을 준다. 우리 것이 아니면 아무것도 하지 않는다. */
	public static void give(final ResourceLocation entry, final LootContext context, final Consumer<ItemStack> output) {
		if (entry.equals(FISH)) {
			output.accept(new ItemStack(fish(context)));
		} else if (entry.equals(SHELLFISH)) {
			BlockPos above = BlockPos.containing(context.getOptionalParameter(LootContextParams.ORIGIN)).above();
			ServerLevel level = context.getLevel();
			List<Fish> locals = level.getFluidState(above).is(FluidTags.WATER) ? Terrain.at(level, above).map(terrain -> Fish.in(terrain, Fish.Method.DIG)).orElse(List.of()) : List.of();
			if (!locals.isEmpty()) {
				output.accept(new ItemStack(Fish.pick(locals, context.getRandom()).item()));
			}
		}
	}

	private static Item fish(final LootContext context) {
		BlockPos hook = BlockPos.containing(context.getOptionalParameter(LootContextParams.ORIGIN));
		Terrain terrain = Terrain.at(context.getLevel(), hook).orElse(null);
		if (terrain == null) {
			return pick(ELSEWHERE.entrySet().stream().toList(), context.getRandom());
		}
		ItemStack rod = context.getOptionalParameter(LootContextParams.TOOL);
		Bait bait = context.getOptionalParameter(LootContextParams.THIS_ENTITY) instanceof FishingHook bobber && bobber.getPlayerOwner() != null
			? Bait.of(Bait.stackBeside(bobber.getPlayerOwner(), rod))
			: null;
		int rareBonus = BetterRodItem.rareBonus(rod);
		return pick(Fish.in(terrain, Fish.Method.ROD).stream().map(fish -> Map.entry(fish.item(), fish.weight(bait, rareBonus))).toList(), context.getRandom());
	}

	private static Item pick(final List<Map.Entry<Item, Integer>> candidates, final RandomSource random) {
		int index = random.nextInt(candidates.stream().mapToInt(Map.Entry::getValue).sum());
		for (Map.Entry<Item, Integer> candidate : candidates) {
			index -= candidate.getValue();
			if (index < 0) {
				return candidate.getKey();
			}
		}
		throw new IllegalStateException();
	}
}
