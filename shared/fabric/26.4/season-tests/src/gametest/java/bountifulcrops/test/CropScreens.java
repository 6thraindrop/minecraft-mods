package bountifulcrops.test;

import bountifulcrops.core.BountifulCore;
import bountifulcrops.core.FieldCropBlock;
import bountifulcrops.core.FruitLeavesBlock;
import bountifulcrops.core.HangingFruitBlock;
import bountifulcrops.core.MushroomCropBlock;
import bountifulcrops.core.TrellisCropBlock;
import bountifulcrops.core.VanillaCrops;
import bountifulcrops.core.WaterCropBlock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 게임을 켜서 모든 작물을 심어 놓고 사진을 찍는다. 그림을 눈으로 확인하기 위한 것이라 합격과 불합격은 없다. */
public class CropScreens implements FabricClientGameTest {
	private static final int GROUND = -61;
	private static final int PER_SHOT = 8;
	private ClientGameTestContext context;
	private TestServerContext server;
	private int plot;

	@Override
	public void runTest(final ClientGameTestContext context) {
		this.context = context;
		context.runOnClient(client -> {
			client.getLanguageManager().setSelected("ko_kr");
			client.options.languageCode = "ko_kr";
			client.options.fov().set(45);
			client.reloadResourcePacks();
		});
		context.waitTicks(5);
		context.waitFor(client -> client.gui.overlay() == null);
		// 환경 변수 CROP_SCREENS에 이름을 넣으면 그 장면만 찍는다
		String only = System.getenv("CROP_SCREENS");
		if (only == null || only.contains("nature")) {
			try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> settings.setSeed("20261225")).create()) {
				this.prepare(world);
				new WildScreens(context, world).run();
			}
		}
		if ("nature".equals(only)) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			this.prepare(world);
			Map<String, Runnable> scenes = new LinkedHashMap<>();
			scenes.put("field", this::fieldCrops);
			scenes.put("trellis", this::trellisCrops);
			scenes.put("water", this::waterCrops);
			scenes.put("mushroom", this::mushrooms);
			scenes.put("wall", this::wallMushrooms);
			scenes.put("tree", this::treeParts);
			scenes.put("wild", this::wildCrops);
			scenes.put("season", this::trees);
			scenes.put("snow", this::snow);
			scenes.put("greenhouse", this::greenhouse);
			scenes.put("tropics", this::tropics);
			scenes.put("climates", this::winterByClimate);
			scenes.put("vanilla", this::vanillaRules);
			scenes.put("item", this::items);
			scenes.put("produce", this::produce);
			scenes.put("irrigation", () -> new IrrigationScreens(context, this.server).run());
			scenes.forEach((name, scene) -> {
				if (only == null || only.contains(name)) {
					scene.run();
				}
			});
		}
	}

	private void prepare(final TestSingleplayerContext world) {
		this.server = world.getServer();
		for (String command : List.of("gamerule minecraft:send_command_feedback false", "gamemode spectator @a", "gamerule minecraft:spawn_mobs false", "gamerule minecraft:random_tick_speed 0",
			"gamerule minecraft:advance_time false", "gamerule minecraft:advance_weather false", "time set 5000", "weather clear")) {
			this.server.runCommand(command);
		}
	}

	private static List<Block> blocks(final Predicate<Block> wanted) {
		return BuiltInRegistries.BLOCK.stream().filter(block -> OurMods.has(BuiltInRegistries.BLOCK.getKey(block).getNamespace())).filter(wanted).toList();
	}

	private interface Planter {
		void plant(ServerLevel level, Block block, BlockPos ground);
	}

	/** 한 장에 여덟 종씩 두 칸 간격으로 놓고, 북쪽 위에서 내려다보며 찍는다. */
	private void show(final String name, final List<Block> all, final int distance, final Planter planter) {
		for (int from = 0; from < all.size(); from += PER_SHOT) {
			List<Block> row = all.subList(from, Math.min(from + PER_SHOT, all.size()));
			int z = this.nextPlot();
			this.server.runOnServer(server -> {
				for (int i = 0; i < row.size(); i++) {
					planter.plant(server.overworld(), row.get(i), new BlockPos(-i * 2, GROUND, z));
				}
			});
			System.out.println("SCREEN " + name + "-" + from / PER_SHOT + " " + row.stream().map(block -> BuiltInRegistries.BLOCK.getKey(block).getPath()).toList());
			this.shoot(name + "-" + from / PER_SHOT, -6.5, -56, z - distance, 27);
		}
	}

	private int nextPlot() {
		return ++this.plot * 48;
	}

	private void shoot(final String name, final double x, final double y, final double z, final int pitch) {
		this.shoot(name, x, y, z, pitch, 0);
	}

	private void shoot(final String name, final double x, final double y, final double z, final int pitch, final int yaw) {
		this.server.runCommand("tp @a " + x + " " + y + " " + z + " " + yaw + " " + pitch);
		this.context.waitTicks(25);
		this.context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1280, 720).disableCounterPrefix());
	}

	/** 옆 블록에 알리지 않고 놓아서, 기후가 맞지 않아도 그대로 서 있게 한다. */
	private static void put(final ServerLevel level, final BlockPos pos, final BlockState state) {
		level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}

	private static BlockState aged(final Block block, final int age) {
		return block.defaultBlockState().setValue(FieldCropBlock.AGE, age);
	}

	private void fieldCrops() {
		this.show("1-field", blocks(b -> b instanceof FieldCropBlock && !(b instanceof TrellisCropBlock) && !(b instanceof WaterCropBlock)), 7, (level, block, ground) -> {
			int[] ages = {2, 4, 7};
			for (int row = 0; row < ages.length; row++) {
				put(level, ground.south(row * 2), Blocks.FARMLAND.defaultBlockState());
				put(level, ground.south(row * 2).above(), aged(block, ages[row]));
			}
		});
	}

	private void trellisCrops() {
		this.show("2-trellis", blocks(b -> b instanceof TrellisCropBlock), 7, (level, block, ground) -> {
			int[] ages = {2, 4, 7};
			for (int row = 0; row < ages.length; row++) {
				put(level, ground.south(row * 2), Blocks.FARMLAND.defaultBlockState());
				put(level, ground.south(row * 2).above(), aged(block, ages[row]));
				if (ages[row] == 7) {
					put(level, ground.south(row * 2).above(2), aged(block, 7).setValue(TrellisCropBlock.HALF, DoubleBlockHalf.UPPER));
				}
			}
		});
	}

	private void waterCrops() {
		this.show("3-water", blocks(b -> b instanceof WaterCropBlock), 7, (level, block, ground) -> {
			int[] ages = {2, 4, 7};
			for (int row = 0; row < 6; row++) {
				put(level, ground.south(row), Blocks.WATER.defaultBlockState());
				put(level, ground.south(row).east(), Blocks.WATER.defaultBlockState());
				if (row % 2 == 0) {
					put(level, ground.south(row), aged(block, ages[row / 2]));
				}
			}
		});
	}

	/** 배지 위의 버섯을 앞에서 뒤로 자라는 순서대로 놓고, 맨 뒤는 다 자란 것을 통나무에 올려 가까이 찍는다. */
	private void mushrooms() {
		Block substrate = blocks(b -> BuiltInRegistries.BLOCK.getKey(b).getPath().equals("mushroom_substrate")).getFirst();
		List<Block> all = blocks(b -> b instanceof MushroomCropBlock);
		for (int from = 0; from < all.size(); from += 4) {
			List<Block> row = all.subList(from, Math.min(from + 4, all.size()));
			int z = this.nextPlot();
			this.server.runOnServer(server -> {
				for (int i = 0; i < row.size(); i++) {
					BlockState crop = row.get(i).defaultBlockState().setValue(MushroomCropBlock.SUPPORT, Direction.DOWN);
					for (int age = 0; age <= MushroomCropBlock.MAX_AGE; age++) {
						BlockPos base = new BlockPos(-i * 2, GROUND + 1, z + age);
						put(server.overworld(), base, substrate.defaultBlockState());
						put(server.overworld(), base.above(), crop.setValue(MushroomCropBlock.AGE, age));
					}
					BlockPos log = new BlockPos(-i * 2, GROUND + 1, z + 5);
					put(server.overworld(), log, Blocks.OAK_LOG.defaultBlockState());
					put(server.overworld(), log.above(), Blocks.OAK_LOG.defaultBlockState());
					put(server.overworld(), log.above(2), crop.setValue(MushroomCropBlock.AGE, MushroomCropBlock.MAX_AGE));
				}
			});
			System.out.println("SCREEN 4-mushroom-" + from / 4 + " " + row.stream().map(block -> BuiltInRegistries.BLOCK.getKey(block).getPath()).toList());
			this.shoot("4-mushroom-" + from / 4, -2.5, -56.6, z - 4.6, 24);
		}
	}

	/** 통나무 옆면의 버섯을 아래부터 위로 자라는 순서대로 놓고, 앞과 비스듬한 옆에서 가까이 찍는다. */
	private void wallMushrooms() {
		List<Block> all = blocks(b -> b instanceof MushroomCropBlock);
		for (int from = 0; from < all.size(); from += 4) {
			List<Block> row = all.subList(from, Math.min(from + 4, all.size()));
			int z = this.nextPlot();
			this.server.runOnServer(server -> {
				for (int i = 0; i < row.size(); i++) {
					for (int age = 0; age <= MushroomCropBlock.MAX_AGE; age++) {
						BlockPos log = new BlockPos(-i * 2, GROUND + 1 + age, z);
						put(server.overworld(), log, Blocks.OAK_LOG.defaultBlockState());
						put(server.overworld(), log.north(), row.get(i).defaultBlockState().setValue(MushroomCropBlock.AGE, age).setValue(MushroomCropBlock.SUPPORT, Direction.SOUTH));
					}
					// 다 자란 버섯을 통나무 네 면에 붙인다. 아래는 짙은 나무, 위는 밝은 나무
					for (int up = 0; up < 2; up++) {
						BlockPos log = new BlockPos(-i * 4, GROUND + 1 + up, z + 20);
						put(server.overworld(), log, (up == 0 ? Blocks.DARK_OAK_LOG : Blocks.BIRCH_LOG).defaultBlockState());
						for (Direction side : Direction.Plane.HORIZONTAL) {
							put(server.overworld(), log.relative(side), row.get(i).defaultBlockState().setValue(MushroomCropBlock.AGE, MushroomCropBlock.MAX_AGE).setValue(MushroomCropBlock.SUPPORT, side.getOpposite()));
						}
					}
				}
			});
			System.out.println("SCREEN 4-wall-" + from / 4 + " " + row.stream().map(block -> BuiltInRegistries.BLOCK.getKey(block).getPath()).toList());
			this.shoot("4-wall-" + from / 4 + "-front", -2.5, -59.2, z - 6.5, 5);
			this.shoot("4-wall-" + from / 4 + "-side", 1.5, -58, z - 5.5, 18, 35);
			this.shoot("4-around-" + from / 4 + "-a", 0.8, -57.6, z + 20 - 8.6, 12, 35);
			this.shoot("4-around-" + from / 4 + "-b", -11.8, -57.6, z + 20 + 9.6, 12, 215);
		}
	}

	private static Block sibling(final Block block, final String from, final String to) {
		return BuiltInRegistries.BLOCK.getValue(BuiltInRegistries.BLOCK.getKey(block).withPath(path -> path.replace(from, to)));
	}

	private void treeParts() {
		this.show("5-tree", blocks(b -> b instanceof FruitLeavesBlock), 7, (level, block, ground) -> {
			put(level, ground.above(), sibling(block, "_fruit_leaves", "_sapling").defaultBlockState());
			for (int age = 0; age <= HangingFruitBlock.RIPE; age++) {
				BlockPos leaf = ground.south(4).above(6 - age * 2);
				put(level, leaf, block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
				put(level, leaf.below(), ((FruitLeavesBlock)block).fruit().defaultBlockState().setValue(HangingFruitBlock.AGE, age));
			}
		});
	}

	private void wildCrops() {
		List<String> special = List.of("grape", "kiwi", "hop", "passion_fruit", "green_grape", "black_pepper", "vanilla_bean", "cabbage",
			"onion", "tomato", "cilantro", "sugar_beet", "lemongrass", "strawberry", "saffron", "ginseng");
		this.show("6-wild", blocks(b -> special.stream().anyMatch(id -> BuiltInRegistries.BLOCK.getKey(b).getPath().equals("wild_" + id))), 7,
			(level, block, ground) -> put(level, ground.south(2).above(), block.defaultBlockState()));
	}

	private void trees() {
		int z = this.nextPlot();
		List<String> kinds = List.of("apple", "banana", "peach", "coconut", "pine_nut", "orange");
		this.server.runOnServer(server -> {
			for (int i = 0; i < kinds.size(); i++) {
				server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "place feature orchardist:" + kinds.get(i) + "_tree " + -i * 8 + " " + (GROUND + 1) + " " + (z + i % 2 * 3));
			}
			ServerLevel level = server.overworld();
			for (BlockPos pos : BlockPos.betweenClosed(-48, GROUND, z - 8, 8, GROUND + 20, z + 12)) {
				BlockState state = level.getBlockState(pos);
				if (state.getBlock() instanceof FruitLeavesBlock leaves && level.getBlockState(pos.below()).isAir()) {
					put(level, pos.below(), leaves.fruit().defaultBlockState().setValue(HangingFruitBlock.AGE, Math.floorMod(pos.getX() + pos.getZ(), HangingFruitBlock.RIPE + 1)));
				}
			}
		});
		for (String season : List.of("spring", "summer", "autumn", "winter")) {
			this.shoot("7-trees-" + season, -20, -54, z - 30, 6);
			this.server.runCommand("time add 240000");
		}
	}

	/** 밭과 나무와 물을 만들어 놓고 겨울에 눈을 내리게 한 뒤, 봄에 녹는 것까지 찍는다. */
	private void snow() {
		int z = this.nextPlot();
		List<String> row = List.of("green_onion", "garlic", "tomato", "corn", "lettuce", "cucumber");
		this.server.runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (int i = 0; i < row.size(); i++) {
				String id = row.get(i) + "_crop";
				Block crop = blocks(b -> BuiltInRegistries.BLOCK.getKey(b).getPath().equals(id)).getFirst();
				for (int k = 0; k < 3; k++) {
					put(level, new BlockPos(-i, GROUND, z + k), Blocks.FARMLAND.defaultBlockState());
					put(level, new BlockPos(-i, GROUND + 1, z + k), aged(crop, 3 + k * 2));
				}
				put(level, new BlockPos(-i, GROUND, z + 3), Blocks.WATER.defaultBlockState());
				put(level, new BlockPos(-i, GROUND, z + 4), Blocks.WATER.defaultBlockState());
			}
			for (int i = 0; i < 2; i++) {
				server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "place feature orchardist:" + (i == 0 ? "apple" : "persimmon") + "_tree " + (-1 - i * 7) + " " + (GROUND + 1) + " " + (z + 9));
			}
		});
		this.shoot("7-snow-0-before", -3.5, -56, z - 8, 20);
		this.server.runCommand("time add 720000");
		this.server.runCommand("weather rain");
		this.server.runCommand("gamerule minecraft:random_tick_speed 200");
		this.context.waitTicks(150);
		this.countCover("winter", z);
		this.shoot("7-snow-1-winter", -3.5, -56, z - 8, 20);
		this.server.runCommand("time add 240000");
		this.server.runCommand("weather clear");
		this.context.waitTicks(150);
		this.countCover("spring", z);
		this.shoot("7-snow-2-spring", -3.5, -56, z - 8, 20);
		this.server.runCommand("gamerule minecraft:random_tick_speed 0");
	}

	/** 겨울 밭의 가운데에만 온실 지붕을 얹어, 9x9 안은 자라고 밖은 시드는 것을 찍는다. 유리 지붕은 온실보다 양옆으로 두 칸씩 넓고, 온실 안의 유리는 온실 블록보다 1칸 높거나 낮다. */
	private void greenhouse() {
		int z = this.nextPlot();
		Block crop = blocks(b -> BuiltInRegistries.BLOCK.getKey(b).getPath().equals("strawberry_crop")).getFirst();
		this.server.runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (int x = -6; x <= 6; x++) {
				for (int k = -4; k <= 4; k++) {
					put(level, new BlockPos(x, GROUND, z + k), Blocks.FARMLAND.defaultBlockState());
					put(level, new BlockPos(x, GROUND + 1, z + k), aged(crop, 3));
					boolean middle = x == 0 && k == 0;
					int roof = x == 0 ? 6 : Math.abs(x) <= 2 ? 7 : Math.abs(x) <= 4 ? 5 : 4;
					put(level, new BlockPos(x, GROUND + roof, z + k), (middle ? BountifulCore.GREENHOUSE : Blocks.GLASS).defaultBlockState());
				}
			}
			for (int x : new int[] {-7, 7}) {
				for (int k : new int[] {-4, 4}) {
					for (int y = 1; y <= 4; y++) {
						put(level, new BlockPos(x, GROUND + y, z + k), Blocks.OAK_LOG.defaultBlockState());
					}
				}
			}
		});
		this.server.runCommand("time add 720000");
		this.server.runCommand("gamerule minecraft:random_tick_speed 200");
		this.context.waitTicks(150);
		this.server.runCommand("gamerule minecraft:random_tick_speed 0");
		this.shoot("7-greenhouse-front", 0.5, -58, z - 15, 7);
		this.shoot("7-greenhouse-top", 0.5, -50, z - 11, 38);
		int[] alive = this.server.computeOnServer(server -> {
			int[] count = new int[2];
			for (BlockPos pos : BlockPos.betweenClosed(-6, GROUND + 1, z - 4, 6, GROUND + 1, z + 4)) {
				if (server.overworld().getBlockState(pos).is(crop)) {
					count[Math.abs(pos.getX()) <= 4 ? 0 : 1]++;
				}
			}
			return count;
		});
		System.out.println("GREENHOUSE alive inside " + alive[0] + " of 81, outside " + alive[1] + " of 36");
		this.server.runCommand("time add 240000");
	}

	/** 왼쪽은 평원, 오른쪽은 사바나로 두고 비가 오는 날을 여름과 겨울에 찍는다. 앞줄은 우기에 자라는 생강, 뒷줄은 건기에 자라는 깨다. */
	private void tropics() {
		int z = this.nextPlot();
		this.server.runCommand("fillbiome -40 -64 " + (z - 16) + " -1 -49 " + (z + 23) + " minecraft:savanna");
		this.server.runCommand("weather rain");
		this.server.runCommand("time add 240000");
		this.growTropics("rainy", z);
		this.server.runCommand("time add 480000");
		this.growTropics("dry", z);
		this.server.runCommand("time add 240000");
		this.server.runCommand("weather clear");
	}

	/** 겨울의 궂은 날. 왼쪽부터 타이가, 늪, 사막이다. 앞줄에는 물을 두고, 늪에는 와사비, 사막에는 멜론을 심는다. */
	private void winterByClimate() {
		int z = this.nextPlot();
		Map<String, int[]> strips = Map.of("taiga", new int[] {8, 39}, "swamp", new int[] {-8, 7}, "desert", new int[] {-40, -9});
		strips.forEach((biome, x) -> this.server.runCommand("fillbiome " + x[0] + " -64 " + (z - 16) + " " + x[1] + " -49 " + (z + 23) + " minecraft:" + biome));
		this.server.runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (int x = -20; x <= 19; x++) {
				// 자작나무 잎은 타이가와 늪에서만 겨울 색이 되어야 한다
				put(level, new BlockPos(x, GROUND + 1, z + 6), Blocks.BIRCH_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
				put(level, new BlockPos(x, GROUND, z), Blocks.WATER.defaultBlockState());
				boolean desert = x < -8;
				Block crop = blocks(b -> BuiltInRegistries.BLOCK.getKey(b).getPath().equals(desert ? "muskmelon_crop" : "wasabi_crop")).getFirst();
				if (desert) {
					put(level, new BlockPos(x, GROUND, z + 1), Blocks.FARMLAND.defaultBlockState());
					put(level, new BlockPos(x, GROUND + 1, z + 1), aged(crop, 3));
				} else if (x < 8) {
					put(level, new BlockPos(x, GROUND, z + 1), aged(crop, 3));
				}
			}
		});
		// 새로 판 자리의 밝기가 계산되기 전에 옆의 물이 얼면 작물이 어둡다고 보고 사라진다
		this.context.waitTicks(20);
		this.server.runCommand("weather rain");
		this.server.runCommand("time add 720000");
		this.server.runCommand("gamerule minecraft:random_tick_speed 200");
		this.context.waitTicks(200);
		this.server.runCommand("gamerule minecraft:random_tick_speed 0");
		this.shoot("7-climates-winter", 0, -53, z - 20, 20);
		this.server.runCommand("time add 240000");
		this.server.runCommand("weather clear");
	}

	/** 바닐라 작물 규칙을 켜고 끌 때, 플레이어의 게임도 서버와 똑같이 판단하는지 본다. 봄이므로 비트는 자라지 못한다. */
	private void vanillaRules() {
		int z = this.nextPlot();
		BlockPos wheat = new BlockPos(0, GROUND + 1, z);
		BlockPos beet = wheat.east();
		this.server.runOnServer(server -> {
			for (BlockPos pos : List.of(wheat, beet)) {
				put(server.overworld(), pos.below(), Blocks.FARMLAND.defaultBlockState());
			}
			put(server.overworld(), wheat, aged(Blocks.WHEAT, 7));
			put(server.overworld(), beet, Blocks.BEETROOTS.defaultBlockState());
		});
		this.server.runCommand("tp @a 0 -58 " + (z - 4));
		this.server.runCommand("gamemode survival @a");
		for (boolean on : new boolean[] {true, false}) {
			this.server.runCommand("gamerule shared_soil:vanilla_crop_rules " + on);
			this.context.waitTicks(20);
			boolean same = this.context.computeOnClient(client -> {
				BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(wheat), Direction.UP, wheat, false);
				boolean harvests = UseBlockCallback.EVENT.invoker().interact(client.player, client.level, InteractionHand.MAIN_HAND, hit) == InteractionResult.SUCCESS;
				boolean blocked = VanillaCrops.isBlocked(client.level, beet, client.level.getBlockState(beet));
				System.out.println("VANILLA rules " + on + ": client harvests " + harvests + ", blocks beetroot " + blocked);
				return harvests == on && blocked == on && client.level.getBlockState(wheat).is(Blocks.WHEAT);
			});
			if (!same) {
				throw new AssertionError("바닐라 작물 규칙이 " + on + "일 때 플레이어의 게임이 서버와 다르게 판단한다");
			}
		}
		this.server.runCommand("gamemode spectator @a");
	}

	private void growTropics(final String season, final int z) {
		Map<String, Integer> rows = Map.of("ginger_crop", 0, "sesame_crop", 2);
		this.server.runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (int x = -9; x <= 8; x++) {
				put(level, new BlockPos(x, GROUND + 1, z + 8), Blocks.ACACIA_LOG.defaultBlockState());
				put(level, new BlockPos(x, GROUND + 2, z + 8), Blocks.ACACIA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
			}
			// 건기에도 밭이 마르지 않게 두 줄 사이에 물을 둔다
			for (int x = -8; x <= -2; x++) {
				put(level, new BlockPos(x, GROUND, z + 1), Blocks.WATER.defaultBlockState());
			}
			rows.forEach((name, row) -> {
				Block crop = blocks(b -> BuiltInRegistries.BLOCK.getKey(b).getPath().equals(name)).getFirst();
				for (int x = -8; x <= -2; x++) {
					put(level, new BlockPos(x, GROUND, z + row), Blocks.FARMLAND.defaultBlockState());
					put(level, new BlockPos(x, GROUND + 1, z + row), aged(crop, 1));
				}
			});
		});
		this.server.runCommand("gamerule minecraft:random_tick_speed 200");
		this.context.waitTicks(200);
		this.server.runCommand("gamerule minecraft:random_tick_speed 0");
		this.shoot("7-tropics-" + season, 0, -56, z - 11, 20);
		System.out.println("TROPICS " + season + this.server.computeOnServer(server -> {
			StringBuilder ages = new StringBuilder();
			rows.forEach((name, row) -> {
				ages.append(' ').append(name).append(" age");
				for (int x = -8; x <= -2; x++) {
					ages.append(' ').append(server.overworld().getBlockState(new BlockPos(x, GROUND + 1, z + row)).getOptionalValue(CropBlock.AGE).orElse(-1));
				}
			});
			return ages.toString();
		}));
	}

	private void countCover(final String season, final int z) {
		int[] found = this.server.computeOnServer(server -> {
			int[] count = new int[2];
			for (BlockPos pos : BlockPos.betweenClosed(-12, GROUND, z - 4, 4, GROUND + 14, z + 14)) {
				BlockState state = server.overworld().getBlockState(pos);
				count[0] += state.is(Blocks.SNOW) ? 1 : 0;
				count[1] += state.is(Blocks.ICE) ? 1 : 0;
			}
			return count;
		});
		System.out.println("SNOW " + season + ": " + found[0] + " snow, " + found[1] + " of 16 water blocks frozen");
	}

	private void items() {
		List<Item> all = BuiltInRegistries.ITEM.stream().filter(item -> OurMods.has(BuiltInRegistries.ITEM.getKey(item).getNamespace()))
			.filter(item -> !BuiltInRegistries.ITEM.getKey(item).getPath().startsWith("wild_") && !BuiltInRegistries.ITEM.getKey(item).getPath().endsWith("_leaves")).toList();
		List<List<Item>> pages = new ArrayList<>();
		for (int from = 0; from < all.size(); from += 54) {
			pages.add(all.subList(from, Math.min(from + 54, all.size())));
		}
		this.server.runCommand("gamemode creative @a");
		for (int page = 0; page < pages.size(); page++) {
			List<Item> items = pages.get(page);
			this.server.runOnServer(server -> {
				SimpleContainer chest = new SimpleContainer(54);
				for (int i = 0; i < items.size(); i++) {
					chest.setItem(i, new ItemStack(items.get(i)));
				}
				server.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider((id, inventory, player) -> ChestMenu.sixRows(id, inventory, chest), Component.literal("작물")));
			});
			this.context.waitTicks(5);
			this.context.takeScreenshot(TestScreenshotOptions.of("8-items-" + page).withSize(1280, 720).disableCounterPrefix());
		}
	}

	/** 상자에 담은 수확물에 마우스를 올려 제철이 나오는 모습을 찍는다. */
	private void produce() {
		List<String> names = List.of("strawberry", "avocado", "shiitake", "strawberry_seeds");
		List<Item> items = names.stream().map(name -> BuiltInRegistries.ITEM.stream()
			.filter(item -> OurMods.has(BuiltInRegistries.ITEM.getKey(item).getNamespace()) && BuiltInRegistries.ITEM.getKey(item).getPath().equals(name)).findFirst().orElseThrow()).toList();
		this.server.runOnServer(server -> {
			SimpleContainer chest = new SimpleContainer(54);
			for (int i = 0; i < items.size(); i++) {
				chest.setItem(i, new ItemStack(items.get(i)));
			}
			server.getPlayerList().getPlayers().getFirst().openMenu(new SimpleMenuProvider((id, inventory, player) -> ChestMenu.sixRows(id, inventory, chest), Component.literal("수확물")));
		});
		this.context.waitTicks(5);
		for (int i = 0; i < names.size(); i++) {
			int x = (176 - 16) / -2 + 8 + i * 18;
			double[] place = this.context.computeOnClient(client -> {
				double scale = client.getWindow().getGuiScale();
				return new double[] {(client.getWindow().getGuiScaledWidth() / 2 + x) * scale, ((client.getWindow().getGuiScaledHeight() - 222) / 2 + 26) * scale};
			});
			this.context.getInput().setCursorPos(place[0], place[1]);
			this.context.waitTicks(3);
			this.context.takeScreenshot("9-produce-" + names.get(i));
		}
	}
}
