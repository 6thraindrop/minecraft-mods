package bountifulcrops.test;

import bountifulcrops.core.BountifulCore;
import bountifulcrops.core.VanillaCrops;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 게임 규칙을 켜면 바닐라 작물에도 모드 작물과 같은 규칙이 적용되고, 끄면 바닐라 그대로인지 확인한다. */
public class VanillaCropRulesTest extends RuleTest {
	@GameTest
	public void vanillaCropsFollowClimate(final GameTestHelper test) {
		withRules(test, () -> checkAllClimates(test));
		test.succeed();
	}

	private static void checkAllClimates(final GameTestHelper test) {
		check(test, Blocks.FARMLAND, Blocks.WHEAT.defaultBlockState(), Biomes.PLAINS, Biomes.JUNGLE);
		check(test, Blocks.FARMLAND, Blocks.CARROTS.defaultBlockState(), Biomes.TAIGA, Biomes.JUNGLE);
		check(test, Blocks.FARMLAND, Blocks.POTATOES.defaultBlockState(), Biomes.PLAINS, Biomes.DESERT);
		check(test, Blocks.FARMLAND, Blocks.BEETROOTS.defaultBlockState(), Biomes.DESERT, Biomes.JUNGLE);
		check(test, Blocks.FARMLAND, Blocks.PUMPKIN_STEM.defaultBlockState(), Biomes.TAIGA, Biomes.DESERT);
		check(test, Blocks.FARMLAND, Blocks.MELON_STEM.defaultBlockState(), Biomes.JUNGLE, Biomes.TAIGA);
		check(test, Blocks.GRASS_BLOCK, Blocks.SWEET_BERRY_BUSH.defaultBlockState(), Biomes.TAIGA, Biomes.DESERT);
		test.setBlock(CROP.north(), Blocks.JUNGLE_LOG);
		check(test, Blocks.STONE, Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.FACING, Direction.NORTH), Biomes.JUNGLE, Biomes.PLAINS);
	}

	/** 바닐라 마을 밭에 있는 작물은 그 마을의 바이옴에서 시들지 않아야 한다. */
	@GameTest
	public void villageFarmsSurvive(final GameTestHelper test) {
		var farms = Map.of(
			Biomes.PLAINS, List.of(Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS),
			Biomes.DESERT, List.of(Blocks.WHEAT, Blocks.BEETROOTS, Blocks.MELON_STEM),
			Biomes.SAVANNA, List.of(Blocks.WHEAT, Blocks.MELON_STEM),
			Biomes.TAIGA, List.of(Blocks.WHEAT, Blocks.POTATOES, Blocks.PUMPKIN_STEM),
			Biomes.SNOWY_PLAINS, List.of(Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES)
		);
		withRules(test, () -> farms.forEach((biome, crops) -> {
			farm(test, biome);
			for (Block crop : crops) {
				test.setBlock(CROP, crop);
				expect(test, !VanillaCrops.isBlocked(test.getLevel(), test.absolutePos(CROP), crop.defaultBlockState()), biome.identifier() + " 마을의 " + crop + "이(가) 자라지 못한다");
			}
		}));
		test.succeed();
	}

	@GameTest
	public void wheatGrowsInGreenhouse(final GameTestHelper test) {
		farm(test, Biomes.JUNGLE);
		test.setBlock(CROP, Blocks.WHEAT);
		test.setBlock(ROOF, Blocks.GLASS);
		test.setBlock(ROOF.east(), BountifulCore.GREENHOUSE);
		withRules(test, () -> tick(test, CROP));
		expect(test, age(test, CROP) == 7, "온실에서는 정글에서도 밀이 자라야 한다");
		test.succeed();
	}

	@GameTest
	public void vanillaCropsAreUnchangedByDefault(final GameTestHelper test) {
		expect(test, !test.getLevel().getGameRules().get(VanillaCrops.ENABLED), "새 월드에서는 규칙이 꺼져 있어야 한다");
		farm(test, Biomes.JUNGLE);
		test.setBlock(CROP, Blocks.WHEAT);
		tick(test, CROP);
		expect(test, age(test, CROP) == 7, "규칙이 꺼져 있으면 정글에서도 밀이 자라야 한다");
		click(test);
		test.assertBlockPresent(Blocks.WHEAT, CROP);

		test.setBlock(CROP, Blocks.WHEAT);
		use(test, test.makeMockPlayer(GameType.SURVIVAL), Items.BONE_MEAL, CROP);
		expect(test, age(test, CROP) > 0, "규칙이 꺼져 있으면 정글에서도 뼛가루가 들어야 한다");
		test.succeed();
	}

	@GameTest
	public void vanillaCropsAreHarvestedByClick(final GameTestHelper test) {
		farm(test, Biomes.PLAINS);
		test.setBlock(CROP, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 6));
		withRules(test, () -> click(test));
		expect(test, age(test, CROP) == 6 && drops(test, Items.WHEAT) == 0, "덜 자란 밀은 수확되지 않아야 한다");
		test.setBlock(CROP, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
		withRules(test, () -> click(test));
		test.assertBlockPresent(Blocks.AIR, CROP);
		test.assertBlockPresent(Blocks.FARMLAND, SOIL);
		expect(test, drops(test, Items.WHEAT) == 1 && drops(test, Items.WHEAT_SEEDS) >= 1, "밀 1개와 씨앗이 나와야 한다");

		test.setBlock(CROP.north(), Blocks.JUNGLE_LOG);
		test.setBlock(CROP, Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.FACING, Direction.NORTH).setValue(CocoaBlock.AGE, 2));
		withRules(test, () -> click(test));
		expect(test, drops(test, Items.COCOA_BEANS) >= 2, "코코아콩이 나와야 한다");
		expect(test, test.getBlockState(CROP).getValue(CocoaBlock.AGE) == 0, "코코아는 다시 열려야 한다");
		test.succeed();
	}

	/** 맞지 않는 바이옴에서는 뼛가루가 듣지 않고 시들며(덤불과 코코아는 멈춘다), 맞는 바이옴에서는 자라야 한다. */
	private static void check(
		final GameTestHelper test, final Block soil, final BlockState crop, final ResourceKey<Biome> right, final ResourceKey<Biome> wrong
	) {
		String name = crop.getBlock().getName().getString();
		test.setBlock(SOIL, soil);
		test.setBlock(CROP, crop);
		boolean survives = crop.is(Blocks.SWEET_BERRY_BUSH) || crop.is(Blocks.COCOA);
		biome(test, wrong);
		use(test, test.makeMockPlayer(GameType.SURVIVAL), Items.BONE_MEAL, CROP);
		expect(test, test.getBlockState(CROP) == crop, name + "에 맞지 않는 바이옴에서 뼛가루가 들었다");
		tick(test, CROP);
		expect(test, test.getBlockState(CROP) == (survives ? crop : block("withered_crop").defaultBlockState()), name + "이(가) 맞지 않는 바이옴에서 잘못 바뀌었다");
		test.setBlock(CROP, crop);
		biome(test, right);
		tick(test, CROP);
		expect(test, test.getBlockState(CROP) != crop, name + "이(가) 맞는 바이옴에서 자라지 않았다");
		for (Direction side : Direction.Plane.HORIZONTAL) {
			test.setBlock(CROP.relative(side), Blocks.AIR);
		}
	}

	/** 게임에서 빈손으로 누를 때 거치는 이벤트를 그대로 부른다. */
	private static void click(final GameTestHelper test) {
		BlockPos absolute = test.absolutePos(CROP);
		Player player = test.makeMockPlayer(GameType.SURVIVAL);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
		UseBlockCallback.EVENT.invoker().interact(player, test.getLevel(), InteractionHand.MAIN_HAND, hit);
	}

	/** 게임 규칙을 켠 동안에만 실행하고, 다른 시험에 영향이 없도록 되돌린다. */
	private static void withRules(final GameTestHelper test, final Runnable action) {
		ServerLevel level = test.getLevel();
		level.getGameRules().set(VanillaCrops.ENABLED, true, level.getServer());
		try {
			action.run();
		} finally {
			level.getGameRules().set(VanillaCrops.ENABLED, false, level.getServer());
		}
	}
}
