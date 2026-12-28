package coppercircuits.test;

import coppercircuits.Content;
import coppercircuits.wire.CopperWireBlockEntity;
import coppercircuits.wire.WireNetwork;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** 피복, 밀랍, 녹, 떼기, 조합법. */
public class CareTest {
	private static final BlockPos SPOT = new BlockPos(2, 2, 2);

	@GameTest
	public void oneCarpetCoatsEightConnectedWires(final GameTestHelper test) {
		Bench bench = new Bench(test);
		List<BlockPos> line = new ArrayList<>();
		for (int i = 0; i < 6; i++) {
			line.add(new BlockPos(i, 2, 1));
		}

		// 모퉁이를 한 번 도는 열 칸
		line.add(new BlockPos(5, 2, 2));
		line.add(new BlockPos(5, 2, 3));
		line.add(new BlockPos(5, 2, 4));
		line.add(new BlockPos(5, 2, 5));
		line.forEach(bench::wire);
		ItemStack carpet = new ItemStack(Items.CARPET.pick(DyeColor.LIME), 2);
		bench.use(carpet, line.getFirst(), Direction.DOWN);
		bench.same(carpet.getCount(), 1, "남은 양탄자");
		for (int i = 0; i < 10; i++) {
			bench.same(bench.strand(line.get(i), Direction.DOWN).coat() == DyeColor.LIME, i < 8, (i + 1) + "번째 칸의 피복");
		}

		ItemStack shears = new ItemStack(Items.SHEARS);
		bench.use(shears, line.getFirst(), Direction.DOWN);
		bench.same(bench.strand(line.getFirst(), Direction.DOWN).coat() == null, true, "가위로 벗긴 피복");
		bench.same(bench.strand(line.get(1), Direction.DOWN).coat(), DyeColor.LIME, "옆 칸의 피복");
		bench.same(shears.getDamageValue(), 1, "가위의 닳은 정도");
		test.assertItemEntityNotPresent(Items.CARPET.pick(DyeColor.LIME));
		test.succeed();
	}

	@GameTest
	public void waxAndAxe(final GameTestHelper test) {
		Bench bench = new Bench(test);
		bench.put(Bench.wire(null, WeatherState.WEATHERED), SPOT, Direction.DOWN);
		ItemStack honeycomb = new ItemStack(Items.HONEYCOMB, 3);
		bench.use(honeycomb, SPOT, Direction.DOWN);
		bench.use(honeycomb, SPOT, Direction.DOWN);
		bench.same(honeycomb.getCount(), 2, "한 번만 쓴 밀랍");
		bench.same(bench.strand(SPOT, Direction.DOWN).waxed(), true, "밀랍");
		ItemStack axe = new ItemStack(Items.IRON_AXE);
		bench.use(axe, SPOT, Direction.DOWN);
		bench.same(bench.strand(SPOT, Direction.DOWN).waxed(), false, "도끼로 벗긴 밀랍");
		bench.same(bench.strand(SPOT, Direction.DOWN).age(), WeatherState.WEATHERED, "밀랍만 벗긴 녹");
		bench.use(axe, SPOT, Direction.DOWN);
		bench.same(bench.strand(SPOT, Direction.DOWN).age(), WeatherState.EXPOSED, "한 단계 벗긴 녹");
		bench.use(axe, SPOT, Direction.DOWN);
		bench.use(axe, SPOT, Direction.DOWN);
		bench.same(bench.strand(SPOT, Direction.DOWN).age(), WeatherState.UNAFFECTED, "모두 벗긴 녹");
		bench.same(axe.getDamageValue(), 3, "도끼의 닳은 정도");
		test.succeed();
	}

	@GameTest
	public void onlyBareWiresRust(final GameTestHelper test) {
		Bench bench = new Bench(test);
		BlockPos bare = new BlockPos(0, 2, 0);
		BlockPos coated = new BlockPos(7, 2, 0);
		BlockPos waxed = new BlockPos(0, 2, 7);
		bench.wire(bare);
		bench.put(Bench.wire(DyeColor.RED, WeatherState.EXPOSED), coated, Direction.DOWN);
		bench.wire(waxed);
		bench.use(new ItemStack(Items.HONEYCOMB), waxed, Direction.DOWN);
		for (int i = 0; i < 3000; i++) {
			test.randomTick(bare);
			test.randomTick(coated);
			test.randomTick(waxed);
		}

		bench.same(bench.strand(bare, Direction.DOWN).age(), WeatherState.OXIDIZED, "피복 없는 전선");
		bench.same(bench.strand(coated, Direction.DOWN).age(), WeatherState.EXPOSED, "피복 전선");
		bench.same(bench.strand(waxed, Direction.DOWN).age(), WeatherState.UNAFFECTED, "밀랍칠한 전선");
		test.succeed();
	}

	@GameTest
	public void rustWaitsForYoungerNeighboursAndWeakensTheSignal(final GameTestHelper test) {
		Bench bench = new Bench(test);
		bench.put(Bench.wire(null, WeatherState.EXPOSED), SPOT, Direction.DOWN);
		bench.wire(SPOT.east());
		test.setBlock(SPOT.west(), Blocks.REDSTONE_BLOCK);
		for (int i = 0; i < 1000; i++) {
			test.randomTick(SPOT);
		}

		bench.same(bench.strand(SPOT, Direction.DOWN).age(), WeatherState.EXPOSED, "덜 녹슨 이웃이 있는 전선");
		bench.same(bench.strength(SPOT.east()), 15, "녹슬기 전 다음 칸");
		test.setBlock(SPOT.east(2), Blocks.STONE);
		for (int i = 0; i < 3000; i++) {
			test.randomTick(SPOT.east());
			test.randomTick(SPOT);
		}

		bench.same(bench.strand(SPOT, Direction.DOWN).age(), WeatherState.OXIDIZED, "함께 녹슨 전선");
		bench.same(bench.strength(SPOT.east()), 14, "산화된 뒤 다음 칸");
		test.succeed();
	}

	@GameTest
	public void droppedWireKeepsItsRust(final GameTestHelper test) {
		Bench bench = new Bench(test);
		bench.put(Bench.wire(null, WeatherState.WEATHERED), SPOT, Direction.DOWN);
		bench.use(new ItemStack(Items.HONEYCOMB), SPOT, Direction.DOWN);
		bench.put(Bench.wire(DyeColor.BLUE, WeatherState.EXPOSED), SPOT, Direction.NORTH);
		var level = test.getLevel();
		var pos = test.absolutePos(SPOT);
		List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, level.getBlockEntity(pos), null, ItemStack.EMPTY);
		bench.same(drops.size(), 2, "떨어진 전선 수");
		ItemStack bare = drops.stream().filter(stack -> stack.is(Content.wireItem(null))).findFirst().orElseThrow();
		ItemStack blue = drops.stream().filter(stack -> stack.is(Content.wireItem(DyeColor.BLUE))).findFirst().orElseThrow();
		bench.same(bare.get(Content.OXIDATION), WeatherState.WEATHERED, "떨어진 전선의 녹");
		bench.same(bare.has(Content.WAXED), true, "떨어진 전선의 밀랍");
		bench.same(blue.get(Content.OXIDATION), WeatherState.EXPOSED, "떨어진 피복 전선의 녹");
		BlockPos other = new BlockPos(5, 2, 5);
		bench.put(bare, other, Direction.DOWN);
		bench.same(bench.strand(other, Direction.DOWN).age(), WeatherState.WEATHERED, "다시 놓은 전선의 녹");
		bench.same(bench.strand(other, Direction.DOWN).waxed(), true, "다시 놓은 전선의 밀랍");
		test.succeed();
	}

	@GameTest
	public void breakingTakesOnlyTheAimedFace(final GameTestHelper test) {
		Bench bench = new Bench(test);
		bench.wire(SPOT, Direction.DOWN);
		bench.wire(SPOT, Direction.NORTH);
		Vec3 eye = test.absoluteVec(new Vec3(2.5, 2.7, 4.5));
		bench.player.snapTo(eye.x, eye.y - bench.player.getEyeHeight(), eye.z, 180, 0);
		bench.player.yHeadRot = 180;
		bench.player.gameMode.destroyBlock(test.absolutePos(SPOT));
		bench.same(bench.state(SPOT).getBlock(), Content.WIRE, "남은 칸");
		bench.strand(SPOT, Direction.DOWN);
		var level = test.getLevel();
		bench.same(WireNetwork.strandAt(level, test.absolutePos(SPOT), Direction.NORTH) == null, true, "겨눈 벽의 전선이 떨어짐");
		test.assertItemEntityCountIs(Content.wireItem(null), SPOT, 3, 1);
		test.succeed();
	}

	@GameTest
	public void fallsWithItsSupportAndWashesAway(final GameTestHelper test) {
		Bench bench = new Bench(test);
		bench.wire(SPOT, Direction.DOWN);
		bench.wire(SPOT, Direction.NORTH);
		test.setBlock(SPOT.north(), Blocks.AIR);
		bench.strand(SPOT, Direction.DOWN);
		int dropped = test.getEntities(EntityTypes.ITEM, SPOT, 3).stream().map(ItemEntity::getItem).mapToInt(ItemStack::getCount).sum();
		bench.same(dropped, 1, "받침과 함께 떨어진 전선");
		test.setBlock(SPOT.below(), Blocks.AIR);
		bench.same(bench.state(SPOT).isAir(), true, "받침이 모두 없어진 칸");
		BlockPos wet = new BlockPos(5, 2, 5);
		bench.wire(wet);
		// 아래로 새지 않게 바닥을 깔아, 물이 전선 쪽으로도 흐르게 한다
		for (Direction side : Direction.Plane.HORIZONTAL) {
			bench.stone(wet.east().relative(side).below());
		}

		bench.stone(wet.east().below());
		test.setBlock(wet.east(), Blocks.WATER);
		test.runAfterDelay(15, () -> {
			bench.same(bench.state(wet).getBlock() == Content.WIRE, false, "물에 씻긴 전선");
			test.succeed();
		});
	}

	@GameTest
	public void savesAndLoads(final GameTestHelper test) {
		Bench bench = new Bench(test);
		test.setBlock(SPOT.west(), Blocks.REDSTONE_BLOCK);
		bench.put(Bench.wire(DyeColor.CYAN, WeatherState.EXPOSED), SPOT, Direction.DOWN);
		bench.wire(SPOT, Direction.NORTH);
		var level = test.getLevel();
		var pos = test.absolutePos(SPOT);
		var tag = level.getBlockEntity(pos).saveWithFullMetadata(level.registryAccess());
		CopperWireBlockEntity copy = (CopperWireBlockEntity)BlockEntity.loadStatic(pos, level.getBlockState(pos), tag, level.registryAccess());
		bench.same(copy.getRenderData(), ((CopperWireBlockEntity)level.getBlockEntity(pos)).getRenderData(), "저장했다가 읽은 모습");
		bench.same(copy.strand(Direction.DOWN).strength(), 15, "읽은 세기");
		test.succeed();
	}

	static ItemStack craft(final GameTestHelper test, final int width, final int height, final List<ItemStack> items) {
		var level = test.getLevel();
		CraftingInput input = CraftingInput.of(width, height, items);
		return level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, level).map(found -> found.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	private static ItemStack coat(final GameTestHelper test, final DyeColor color, final WeatherState age) {
		List<ItemStack> grid = new ArrayList<>();
		for (int i = 0; i < 9; i++) {
			grid.add(i == 4 ? new ItemStack(Items.CARPET.pick(color)) : Bench.wire(null, age));
		}

		return craft(test, 3, 3, grid);
	}

	static void expect(final Bench bench, final ItemStack result, final Item item, final int count) {
		bench.same(result.getItem(), item, "조합 결과");
		bench.same(result.getCount(), count, "조합 개수");
	}

	@GameTest
	public void recipes(final GameTestHelper test) {
		Bench bench = new Bench(test);
		ItemStack ingot = new ItemStack(Items.COPPER_INGOT);
		ItemStack wire = Bench.wire(null, WeatherState.UNAFFECTED);
		expect(bench, craft(test, 3, 1, List.of(ingot, ingot, ingot)), Content.wireItem(null), 12);
		expect(bench, craft(test, 1, 3, List.of(ingot, ingot, ingot)), Items.LIGHTNING_ROD.weathering().unaffected(), 1);
		expect(bench, craft(test, 3, 1, List.of(wire, ingot, new ItemStack(Items.REDSTONE))), Content.TERMINAL.asItem(), 1);
		expect(bench, craft(test, 3, 1, List.of(new ItemStack(Items.REPEATER), ingot, ingot)), Content.REPEATER.asItem(), 1);
		for (DyeColor color : DyeColor.values()) {
			for (WeatherState age : WeatherState.values()) {
				ItemStack coated = coat(test, color, age);
				expect(bench, coated, Content.wireItem(color), 8);
				bench.same(coated.getOrDefault(Content.OXIDATION, WeatherState.UNAFFECTED), age, "피복을 입힌 전선의 녹");
			}
		}

		test.succeed();
	}
}
