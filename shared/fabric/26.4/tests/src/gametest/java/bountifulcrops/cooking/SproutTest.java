package bountifulcrops.cooking;

import bountifulcrops.test.OurMods;
import bountifulcrops.cooking.SproutPotBlock.Seed;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 시루에서 콩나물, 숙주, 엿기름, 무순, 메밀싹을 기르는 규칙을 확인한다. */
public class SproutTest {
	private static final BlockPos POT = new BlockPos(3, 2, 3);

	/** 시루에 넣는 것과 거두는 것. */
	private record Growing(Seed seed, Item planted, Item sprouts, int least, int most) {}

	/** 모드가 아이템을 등록한 뒤에 찾아야 하므로 상수로 두지 않는다. */
	private static List<Growing> all() {
		return List.of(
			new Growing(Seed.SOYBEAN, crop("grains", "soybean"), cooking("soybean_sprouts"), 4, 6),
			new Growing(Seed.MUNG_BEAN, crop("grains", "mung_bean"), cooking("mung_bean_sprouts"), 4, 6),
			new Growing(Seed.BARLEY, crop("grains", "barley"), cooking("barley_malt"), 2, 3),
			new Growing(Seed.DAIKON, crop("vegetables", "daikon_seeds"), cooking("daikon_sprouts"), 4, 6),
			new Growing(Seed.BUCKWHEAT, crop("grains", "buckwheat"), cooking("buckwheat_sprouts"), 4, 6)
		);
	}

	@GameTest(maxTicks = 20000)
	public void seedsBecomeSproutsInTheDark(final GameTestHelper test) {
		test.setBlock(POT, BountifulCooking.SPROUT_POT);
		for (Direction side : Direction.values()) {
			if (side != Direction.DOWN) {
				test.setBlock(POT.relative(side), Blocks.STONE);
			}
		}
		// 빛이 다시 계산될 때까지 기다린다
		test.startSequence().thenWaitUntil(() -> expect(test, test.getLevel().getRawBrightness(test.absolutePos(POT), 0) <= 12, "어두워져야 한다")).thenExecute(() -> {
			for (Growing growing : all()) {
				boolean bucket = growing.seed() == Seed.SOYBEAN;
				grow(test, growing, bucket ? new ItemStack(Items.WATER_BUCKET) : PotionContents.createItemStack(Items.POTION, Potions.WATER), bucket ? Items.BUCKET : Items.GLASS_BOTTLE);
			}
		}).thenSucceed();
	}

	private static void grow(final GameTestHelper test, final Growing growing, final ItemStack water, final Item emptied) {
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		ItemStack left = hold(test, player, new ItemStack(growing.planted(), 2));
		expect(test, left.getCount() == 1 && pot(test).getValue(SproutPotBlock.SEED) == growing.seed(), growing.seed() + "을(를) 1개만 넣어야 하는데 " + left);
		tick(test);
		expect(test, pot(test).getValue(SproutPotBlock.GROWTH) == SproutPotBlock.DRY, "물을 주기 전에는 자라지 않아야 한다");
		left = hold(test, player, water);
		expect(test, left.is(emptied), "물을 주면 빈 그릇이 남아야 하는데 " + left);
		tick(test);
		expect(test, pot(test).getValue(SproutPotBlock.GROWTH) == SproutPotBlock.GROWN, "어두운 곳에서는 다 자라야 하는데 " + pot(test));
		// 다른 것을 들고 있어도 거둘 수 있다
		hold(test, player, new ItemStack(growing.planted()));
		int sprouts = drops(test, growing.sprouts());
		expect(test, sprouts >= growing.least() && sprouts <= growing.most(), growing + "만큼 나와야 하는데 " + sprouts + "개");
		expect(test, pot(test) == BountifulCooking.SPROUT_POT.defaultBlockState(), "거두면 빈 시루가 남아야 하는데 " + pot(test));
	}

	@GameTest
	public void lightStopsSprouts(final GameTestHelper test) {
		test.setBlock(POT, filled(Seed.SOYBEAN, 1));
		tick(test);
		expect(test, pot(test).getValue(SproutPotBlock.GROWTH) == 1, "밝은 곳에서는 나물이 자라지 않아야 한다");
		test.succeed();
	}

	@GameTest
	public void onlySproutingSeedsGoIntoThePot(final GameTestHelper test) {
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		for (Item other : List.of(crop("grains", "red_bean"), crop("vegetables", "daikon"), cooking("barley_malt"), cooking("soybean_sprouts"), Items.WHEAT_SEEDS)) {
			test.setBlock(POT, BountifulCooking.SPROUT_POT);
			hold(test, player, new ItemStack(other));
			expect(test, pot(test).getValue(SproutPotBlock.SEED) == Seed.NONE, "시루에 " + other + "을(를) 넣을 수 없어야 한다");
		}
		test.succeed();
	}

	@GameTest
	public void brokenPotDropsWhatIsInside(final GameTestHelper test) {
		for (Growing growing : all()) {
			for (int growth = 0; growth <= SproutPotBlock.GROWN; growth++) {
				List<ItemStack> drops = Block.getDrops(filled(growing.seed(), growth), test.getLevel(), test.absolutePos(POT), null, null, new ItemStack(Items.IRON_PICKAXE));
				boolean grown = growth == SproutPotBlock.GROWN;
				int sprout = count(drops, growing.sprouts());
				expect(test, count(drops, cooking("sprout_pot")) == 1 && drops.size() == 2, "시루와 든 것 한 가지가 나와야 하는데 " + drops);
				expect(test, count(drops, growing.planted()) == (grown ? 0 : 1) && (grown ? sprout >= growing.least() && sprout <= growing.most() : sprout == 0), growth + "단계의 시루에서 나온 것이 틀렸다: " + drops);
			}
		}
		expect(test, Block.getDrops(BountifulCooking.SPROUT_POT.defaultBlockState(), test.getLevel(), test.absolutePos(POT), null, null, ItemStack.EMPTY).size() == 1, "빈 시루는 맨손으로 부숴도 시루만 나와야 한다");
		test.succeed();
	}

	@GameTest
	public void potIsMadeFromBricks(final GameTestHelper test) {
		ItemStack brick = new ItemStack(Items.BRICK), none = ItemStack.EMPTY;
		CraftingInput input = CraftingInput.of(3, 2, List.of(brick, none, brick, brick, brick, brick));
		ItemStack made = test.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, test.getLevel()).map(recipe -> recipe.value().assemble(input)).orElse(none);
		expect(test, made.is(cooking("sprout_pot")) && made.getCount() == 1, "벽돌 5개로 시루 1개가 나와야 하는데 " + made);
		test.succeed();
	}

	private static int count(final List<ItemStack> stacks, final Item item) {
		return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	private static BlockState filled(final Seed seed, final int growth) {
		return BountifulCooking.SPROUT_POT.defaultBlockState().setValue(SproutPotBlock.SEED, seed).setValue(SproutPotBlock.GROWTH, growth);
	}

	private static BlockState pot(final GameTestHelper test) {
		return test.getBlockState(POT);
	}

	/** 아이템을 들고 시루를 누른 뒤 손에 남은 것을 돌려준다. */
	private static ItemStack hold(final GameTestHelper test, final Player player, final ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		test.useBlock(POT, player, new BlockHitResult(Vec3.atCenterOf(test.absolutePos(POT)), Direction.UP, test.absolutePos(POT), false));
		return player.getMainHandItem();
	}

	/** 무작위 틱을 여러 번 준다. 게임처럼 틱을 받는 상태일 때만 준다. */
	private static void tick(final GameTestHelper test) {
		BlockPos pos = test.absolutePos(POT);
		for (int i = 0; i < 200 && pot(test).isRandomlyTicking(); i++) {
			pot(test).randomTick(test.getLevel(), pos, test.getLevel().getRandom());
		}
	}

	private static int drops(final GameTestHelper test, final Item item) {
		return count(test.getEntities(EntityTypes.ITEM, POT, 4.0).stream().map(ItemEntity::getItem).toList(), item);
	}

	private static Item cooking(final String name) {
		return BuiltInRegistries.ITEM.getOptional(BountifulCooking.id(name)).orElseThrow();
	}

	private static Item crop(final String module, final String name) {
		return BuiltInRegistries.ITEM.getOptional(Identifier.fromNamespaceAndPath(OurMods.id(module), name)).orElseThrow();
	}

	private static void expect(final GameTestHelper test, final boolean condition, final String message) {
		test.assertTrue(condition, Component.literal(message));
	}
}
