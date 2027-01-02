package slabs.test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChangeOverTimeBlock;
import net.minecraft.world.level.block.state.BlockState;
import slabs.MiniBlock;
import slabs.Slabs;
import slabs.VerticalSlabBlock;
import slabs.VerticalSlabBlock.Place;

/** 모든 재료가 바닐라 반블록과 같은 성질을 갖는지 본다. */
public class MaterialTest {
	private static final Set<String> SLAB_TAGS = Set.of("slabs", "wooden_slabs", "wool_slabs", "concrete_slabs", "ancient_city_replaceable");

	@GameTest
	public void count(final GameTestHelper test) {
		new Bench(test).same(Slabs.FAMILIES.size(), 105, "재료 수");
		test.succeed();
	}

	@GameTest
	public void drops(final GameTestHelper test) {
		Bench bench = new Bench(test);
		Slabs.FAMILIES.forEach((slab, family) -> {
			bench.same(drops(bench, family.middle().defaultBlockState()), "1 " + slab.asItem(), "중앙");
			for (Place place : Place.values()) {
				String expected = (place == Place.DOUBLE ? 2 : 1) + " " + family.vertical().asItem();
				bench.same(drops(bench, family.vertical().defaultBlockState().setValue(VerticalSlabBlock.PLACE, place)), expected, "세로");
			}

			for (int count = 1; count <= 8; count++) {
				bench.same(drops(bench, family.mini().defaultBlockState().setValue(MiniBlock.COUNT, count)), count + " " + family.mini().asItem(), "미니");
			}
		});
		test.succeed();
	}

	private static String drops(final Bench bench, final BlockState state) {
		List<ItemStack> drops = Block.getDrops(state, bench.level, bench.test.absolutePos(BlockPos.ZERO), null, null, ItemStack.EMPTY);
		return drops.stream().map(stack -> stack.getCount() + " " + stack.getItem()).collect(Collectors.joining(", "));
	}

	@GameTest
	public void tagsAndStrength(final GameTestHelper test) {
		Bench bench = new Bench(test);
		Slabs.FAMILIES.forEach((slab, family) -> {
			for (Block part : List.of(family.middle(), family.vertical(), family.mini())) {
				bench.same(tags(part), tags(slab), part + " 태그");
				bench.same(part.defaultDestroyTime(), slab.defaultDestroyTime(), part + " 단단함");
				bench.same(part.getExplosionResistance(), slab.getExplosionResistance(), part + " 폭발 저항");
				bench.same(part.getFriction(), slab.getFriction(), part + " 미끄러움");
				bench.same(part.defaultBlockState().requiresCorrectToolForDrops(), slab.defaultBlockState().requiresCorrectToolForDrops(), part + " 도구");
				bench.same(
					String.valueOf(FlammableBlockRegistry.getDefaultInstance().get(part).getBurnOdds()),
					String.valueOf(FlammableBlockRegistry.getDefaultInstance().get(slab).getBurnOdds()), part + " 불"
				);
			}

			boolean fuel = slab.asItem().components().has(DataComponents.COOKING_FUEL);
			bench.same(family.vertical().asItem().components().has(DataComponents.COOKING_FUEL), fuel, slab + " 세로 연료");
			bench.same(family.mini().asItem().components().has(DataComponents.COOKING_FUEL), fuel, slab + " 미니 연료");
		});
		test.succeed();
	}

	private static Set<String> tags(final Block block) {
		return block.defaultBlockState().tags().map(tag -> tag.location()).filter(tag -> tag.getNamespace().equals("minecraft")).map(tag -> tag.getPath()).filter(tag -> !SLAB_TAGS.contains(tag)).collect(Collectors.toSet());
	}

	@GameTest
	public void recipes(final GameTestHelper test) {
		Bench bench = new Bench(test);
		Slabs.FAMILIES.forEach((slab, family) -> {
			bench.same(craft(bench, 1, 3, slab), "3 " + family.vertical().asItem(), "반블록 셋을 세로로");
			bench.same(craft(bench, 1, 1, family.vertical()), "1 " + slab.asItem(), "세로 반블록 하나");
			bench.same(craft(bench, 1, 1, slab), "4 " + family.mini().asItem(), "반블록 하나");
			bench.same(craft(bench, 2, 2, family.mini()), "1 " + slab.asItem(), "미니 넷");
		});
		test.succeed();
	}

	private static String craft(final Bench bench, final int width, final int height, final Block block) {
		CraftingInput input = CraftingInput.of(width, height, java.util.Collections.nCopies(width * height, new ItemStack(block)));
		var recipe = bench.level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, bench.level);
		if (recipe.isEmpty()) {
			return "없음 " + BuiltInRegistries.BLOCK.getKey(block);
		}

		ItemStack result = recipe.get().value().assemble(input);
		return result.getCount() + " " + result.getItem();
	}

	/** 구리 조각이 녹슬고, 밀랍을 입고, 긁혀도 자리와 개수가 그대로다. */
	@GameTest
	public void copper(final GameTestHelper test) {
		Bench bench = new Bench(test);
		BlockPos floor = new BlockPos(3, 1, 3);
		BlockPos pos = floor.above();
		test.setBlock(floor, Blocks.STONE);
		Slabs.Family fresh = Slabs.FAMILIES.get(Blocks.CUT_COPPER_SLAB.weathering().unaffected());
		Slabs.Family exposed = Slabs.FAMILIES.get(Blocks.CUT_COPPER_SLAB.weathering().exposed());
		Slabs.Family waxed = Slabs.FAMILIES.get(Blocks.CUT_COPPER_SLAB.waxed().exposed());
		bench.use(fresh.mini(), floor, Direction.UP, 0.5, 1, 0.9, Direction.NORTH, false);
		bench.use(fresh.mini(), pos, Direction.UP, 0.5, 0.5, 0.9, Direction.NORTH, false);
		String box = "4 0 8 - 12 16 16";
		bench.same(bench.box(pos), box, "새 구리");
		BlockState next = ((ChangeOverTimeBlock<?>) fresh.mini()).getNext(bench.state(pos)).orElseThrow();
		test.getLevel().setBlockAndUpdate(test.absolutePos(pos), next);
		bench.check(bench.state(pos).is(exposed.mini()), "녹슨 구리 " + bench.state(pos));
		bench.same(bench.box(pos), box, "녹슨 구리");
		bench.use(Items.HONEYCOMB, pos, Direction.UP, 0.5, 1, 0.9, Direction.NORTH, false);
		bench.check(bench.state(pos).is(waxed.mini()), "밀랍칠 " + bench.state(pos));
		bench.same(bench.box(pos), box, "밀랍칠한 구리");
		bench.use(Items.IRON_AXE, pos, Direction.UP, 0.5, 1, 0.9, Direction.NORTH, false);
		bench.use(Items.IRON_AXE, pos, Direction.UP, 0.5, 1, 0.9, Direction.NORTH, false);
		bench.check(bench.state(pos).is(fresh.mini()), "긁은 구리 " + bench.state(pos));
		bench.same(bench.box(pos), box, "긁은 구리");
		for (Block part : List.of(fresh.middle(), fresh.vertical())) {
			test.setBlock(pos, part);
			bench.use(Items.HONEYCOMB, pos, Direction.UP, 0.5, 1, 0.5, Direction.NORTH, false);
			bench.check(bench.state(pos).getBlock() != part, part + " 밀랍칠");
		}

		test.succeed();
	}
}
