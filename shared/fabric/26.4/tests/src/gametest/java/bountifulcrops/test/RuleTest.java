package bountifulcrops.test;

import bountifulcrops.core.Growing;
import bountifulcrops.core.HangingFruitBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.behavior.HarvestFarmland;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 재배 규칙 시험이 함께 쓰는 도우미. 바이옴을 바꾸고 확인하는 일을 한 틱 안에서 끝내므로 시험끼리 바이옴이 섞이지 않는다. */
abstract class RuleTest {
	/** 이만큼 틱을 주면 맞는 기후의 작물은 다 자란다. */
	static final int MANY_TICKS = 3000;
	static final BlockPos SOIL = new BlockPos(3, 1, 3);
	static final BlockPos CROP = SOIL.above();
	static final BlockPos ROOF = CROP.above(3);

	static void farm(final GameTestHelper test, final ResourceKey<Biome> biome) {
		biome(test, biome);
		test.setBlock(SOIL, Blocks.FARMLAND);
	}

	static void biome(final GameTestHelper test, final ResourceKey<Biome> biome) {
		Registry<Biome> biomes = test.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
		Holder<Biome> holder = biomes.getOrThrow(biome);
		BlockPos center = test.absolutePos(CROP);
		// 이미 그 바이옴이면 바뀐 것이 없다는 오류가 오므로, 결과는 아래에서 직접 확인한다
		FillBiomeCommand.fill(test.getLevel(), center.offset(-12, -8, -12), center.offset(12, 16, 12), holder);
		expect(test, test.getLevel().getBiome(center).is(biome), "시험할 바이옴으로 바뀌지 않았다");
	}

	/** 그 자리에 있는 블록에 무작위 틱을 여러 번 준다. 게임처럼 틱을 받는 상태일 때만 준다. */
	static void tick(final GameTestHelper test, final BlockPos pos) {
		ServerLevel level = test.getLevel();
		BlockPos absolute = test.absolutePos(pos);
		Block block = level.getBlockState(absolute).getBlock();
		for (int i = 0; i < MANY_TICKS; i++) {
			BlockState state = level.getBlockState(absolute);
			if (!state.is(block) || !state.isRandomlyTicking()) {
				return;
			}
			state.randomTick(level, absolute, level.getRandom());
		}
	}

	/** 버섯이 자랄 만큼 어두워진 다음에 한다. 빛은 다른 스레드가 계산하므로 틱을 세지 않고 바뀔 때까지 기다린다. */
	static void whenDark(final GameTestHelper test, final Runnable check) {
		test.startSequence().thenWaitUntil(() -> expect(test, Growing.isDarkEnough(test.getLevel(), test.absolutePos(CROP)), "아직 어두워지지 않았다")).thenExecute(check::run).thenExecute(test::succeed);
	}

	/** 아이템을 들고 블록의 윗면을 누른다. */
	static void use(final GameTestHelper test, final Player player, final Item item, final BlockPos pos) {
		use(test, player, item, pos, Direction.UP);
	}

	static void use(final GameTestHelper test, final Player player, final Item item, final BlockPos pos, final Direction face) {
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
		BlockPos absolute = test.absolutePos(pos);
		test.useBlock(pos, player, new BlockHitResult(Vec3.atCenterOf(absolute), face, absolute, false));
	}

	static boolean hasWild(final GameTestHelper test, final ResourceKey<Biome> biome, final Identifier wild) {
		ResourceKey<?> key = ResourceKey.create(Registries.PLACED_FEATURE, wild);
		return test.getLevel()
			.registryAccess()
			.lookupOrThrow(Registries.BIOME)
			.getOrThrow(biome)
			.value()
			.getGenerationSettings()
			.features()
			.stream()
			.anyMatch(step -> step.stream().anyMatch(feature -> feature.unwrapKey().filter(key::equals).isPresent()));
	}

	static int drops(final GameTestHelper test, final Item item) {
		return test.getEntities(EntityTypes.ITEM, CROP, 6.0).stream().map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	/** 조합대의 왼쪽 위부터 차례로 놓고 만든다. 빈칸은 {@code Items.AIR}로 적는다. */
	static ItemStack craft(final GameTestHelper test, final Item... items) {
		List<ItemStack> stacks = new ArrayList<>(Stream.of(items).map(ItemStack::new).toList());
		while (stacks.size() < 9) {
			stacks.add(ItemStack.EMPTY);
		}
		CraftingInput input = CraftingInput.of(3, 3, stacks);
		return test.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, test.getLevel()).map(recipe -> recipe.value().assemble(input)).orElse(ItemStack.EMPTY);
	}

	/** 그 자리에 선 바닐라 농부가 거두고 심는 일을 하게 한다. */
	static void letFarmerWork(final GameTestHelper test, final BlockPos pos, final Item... seeds) {
		ServerLevel level = test.getLevel();
		BlockPos absolute = test.absolutePos(pos);
		Villager farmer = EntityTypes.VILLAGER.create(level, EntitySpawnReason.MOB_SUMMONED);
		farmer.setPos(Vec3.atBottomCenterOf(absolute));
		farmer.setVillagerData(farmer.getVillagerData().withProfession(level.registryAccess(), VillagerProfession.FARMER));
		farmer.getBrain().setMemory(MemoryModuleType.SECONDARY_JOB_SITE, List.of(GlobalPos.of(level.dimension(), absolute.below())));
		Stream.of(seeds).forEach(seed -> farmer.getInventory().addItem(new ItemStack(seed)));
		HarvestFarmland work = new HarvestFarmland();
		if (work.tryStart(level, farmer, 1)) {
			for (int time = 2; time < 60; time++) {
				work.tickOrStop(level, farmer, time);
			}
		}
	}

	/** CROP 옆에서 물을 흘려보낸다. 물은 가장 가까운 낭떠러지로만 흐르므로, CROP 쪽만 비우고 막는다. */
	static void pourOnto(final GameTestHelper test) {
		BlockPos spring = CROP.east();
		test.setBlock(spring.below(), Blocks.STONE);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (side != Direction.WEST) {
				test.setBlock(spring.relative(side), Blocks.STONE);
			}
		}
		test.setBlock(spring, Blocks.WATER);
	}

	/** 원목 옆에 붙은, 열매를 맺는 잎을 놓는다. 열매는 그 아래에 열린다. */
	static void fruitLeaves(final GameTestHelper test, final BlockPos leaf, final String tree, final Block log) {
		test.setBlock(leaf.below(), Blocks.AIR);
		test.setBlock(leaf.west(), log);
		test.setBlock(leaf, block(tree + "_fruit_leaves").defaultBlockState().setValue(LeavesBlock.DISTANCE, 1));
	}

	/** 잎에 틱을 주어 꽃을 피우고, 꽃에 틱을 주어 익힌다. */
	static void bearFruit(final GameTestHelper test, final BlockPos leaf) {
		tick(test, leaf);
		tick(test, leaf.below());
	}

	static boolean isRipe(final GameTestHelper test, final BlockPos leaf) {
		BlockState state = test.getBlockState(leaf.below());
		return state.getBlock() instanceof HangingFruitBlock && state.getValue(HangingFruitBlock.AGE) == HangingFruitBlock.RIPE;
	}

	static int age(final GameTestHelper test, final BlockPos pos) {
		return test.getBlockState(pos).getValue(CropBlock.AGE);
	}

	static BlockState aged(final String name, final int age) {
		return block(name).defaultBlockState().setValue(CropBlock.AGE, age);
	}

	static Block block(final String name) {
		return BuiltInRegistries.BLOCK.getOptional(id(name)).orElseThrow();
	}

	static Item item(final String name) {
		return BuiltInRegistries.ITEM.getOptional(id(name)).orElseThrow();
	}

	/** 이름만으로 어느 모드의 것인지 찾는다. */
	static Identifier id(final String path) {
		return Stream.concat(BuiltInRegistries.BLOCK.keySet().stream(), BuiltInRegistries.ITEM.keySet().stream())
			.filter(id -> OurMods.has(id.getNamespace()) && id.getPath().equals(path))
			.findFirst()
			.orElseThrow(() -> new IllegalArgumentException("등록되지 않음: " + path));
	}

	/** 심는 아이템의 이름 아래에 나오는 설명을 번역 키로 바꿔 돌려준다. */
	static List<String> tooltip(final GameTestHelper test, final Item item) {
		return new ItemStack(item)
			.getTooltipLines(Item.TooltipContext.of(test.getLevel()), null, TooltipFlag.NORMAL)
			.stream()
			.skip(1)
			.map(line -> line.getContents() instanceof TranslatableContents text ? text.getKey() + "=" + keys((Component)text.getArgs()[0]) : line.getString())
			.toList();
	}

	private static List<String> keys(final Component list) {
		List<String> keys = new ArrayList<>();
		if (list.getContents() instanceof TranslatableContents text) {
			keys.add(text.getKey().replaceAll(".*[.]", ""));
		}
		list.getSiblings().forEach(sibling -> keys.addAll(keys(sibling)));
		return keys;
	}

	static void expect(final GameTestHelper test, final boolean condition, final String message) {
		test.assertTrue(condition, Component.literal(message));
	}
}
