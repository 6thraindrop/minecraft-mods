package bountifulcrops.cooking;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 실제 게임을 켜서 요리책, 도구, 식당, 요리사의 화면을 눌러 보고 사진을 찍는다: {@code gradlew :tests:runClientGameTest}.
 * 환경 변수 COOKING_LOOK에 이름을 쉼표로 적으면 그 부분만 본다(예: 요리책,식당).
 * 사진은 tests/build/run/clientGameTest/screenshots에 남는다. {@code -PvillagerMod}를 주면 요리사 등록소도 본다.
 */
public class CookingLookTest implements FabricClientGameTest {
	private static final int GROUND = -60;
	private static final double EYE = 1.62;
	private static final int BOOK_WIDTH = 308;
	private static final int BOOK_HEIGHT = 204;
	private static final int PER_PAGE = 36;
	private final List<String> failures = new ArrayList<>();
	private ClientGameTestContext context;
	private TestSingleplayerContext world;
	private TestServerContext server;

	@Override
	public void runTest(final ClientGameTestContext context) {
		this.context = context;
		this.language("ko_kr");
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			this.world = world;
			this.server = world.getServer();
			this.command("gamerule minecraft:send_command_feedback false");
			this.command("gamerule minecraft:spawn_mobs false");
			this.command("gamerule minecraft:advance_time false");
			this.command("time set noon");
			this.command("gamemode survival @a");
			// 조합법을 얻었다는 알림이 화면을 가리지 않게 미리 모두 준다
			this.command("recipe give @a *");
			context.waitTicks(130);
			this.section("아이템", this::items);
			this.section("크리에이티브 목록", this::creativeTab);
			this.section("도구 블록", this::blocks);
			this.section("시루", this::sproutPots);
			this.section("소금과 죽순", this::saltAndShoots);
			this.section("도축", this::butchering);
			this.section("죽순", this::risingShoots);
			this.section("도마와 프라이팬", this::handTools);
			this.section("요리책", this::cookbook);
			this.section("도구 화면", this::machines);
			if (FabricLoader.getInstance().isModLoaded("bountiful_seas")) {
				this.section("해산물", this::seafood);
			}
			this.section("취기", this::tipsy);
			this.section("식당", this::restaurants);
			this.section("요리사", this::cook);
			if (FabricLoader.getInstance().isModLoaded("grindset_villager")) {
				this.section("요리사 등록소", this::registry);
			}
			this.language("en_us");
			this.section("영어 화면", this::english);
			this.language("ko_kr");
		}
		if (wanted("광맥")) {
			// 평평한 월드에는 바다가 없으므로 진짜 지형을 따로 만든다
			try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> settings.setSeed("1")).create()) {
				this.world = world;
				this.server = world.getServer();
				this.command("gamerule minecraft:send_command_feedback false");
				this.command("gamerule minecraft:advance_time false");
				this.command("time set noon");
				this.section("광맥", this::saltVein);
			}
		}
		if (!this.failures.isEmpty()) {
			throw new AssertionError("FAILED: " + this.failures);
		}
	}

	private static boolean wanted(final String name) {
		String only = System.getenv("COOKING_LOOK");
		return only == null || List.of(only.split(",")).contains(name);
	}

	/** 한 곳이 실패해도 나머지 화면을 마저 본다. */
	private void section(final String name, final Runnable body) {
		if (!wanted(name)) {
			return;
		}
		try {
			body.run();
		} catch (RuntimeException | AssertionError failure) {
			this.failures.add(name + " - " + failure);
			System.out.println("[cooking-look] FAILED " + name + ": " + failure);
			this.context.takeScreenshot("failed-" + this.failures.size());
		}
		this.context.setScreen(() -> null);
		this.context.waitTicks(3);
	}

	// ---- 볼 것 ----

	private void items() {
		List<Item> all = new ArrayList<>(List.of(BountifulCooking.KITCHEN_KNIFE, BountifulCooking.BUTCHER_KNIFE, BountifulCooking.COOKBOOK, BountifulCooking.BURNT_FOOD, BountifulCooking.STRANGE_FOOD));
		BountifulCooking.TOOLS.values().forEach(tool -> all.add(tool.asItem()));
		all.addAll(BountifulCooking.GATHERED);
		all.addAll(BountifulCooking.SPROUTS);
		all.addAll(BountifulCooking.FOODS.values());
		for (int page = 0; page * PER_PAGE < all.size(); page++) {
			List<Item> shown = all.subList(page * PER_PAGE, Math.min((page + 1) * PER_PAGE, all.size()));
			this.server.runOnServer(s -> {
				player(s).getInventory().clearContent();
				for (int i = 0; i < shown.size(); i++) {
					player(s).getInventory().setItem(i, new ItemStack(shown.get(i)));
				}
			});
			this.context.waitTicks(5);
			this.context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
			this.context.getInput().setCursorPos(2, 2);
			this.context.waitTicks(3);
			this.context.takeScreenshot("1-items-" + page);
			if (page > 0) {
				this.hoverSlot(stack -> stack.is(shown.getLast()));
				this.context.takeScreenshot("1-tooltip-" + page);
			}
			this.context.setScreen(() -> null);
		}
		this.context.runOnClient(client -> all.forEach(item -> {
			String name = new ItemStack(item).getHoverName().getString();
			check(!name.contains("."), "이름이 없다: " + name);
		}));
	}

	/** 시루와 싹은 작물 모드에 따라 목록에 나온다. 여기에는 모든 작물 모드가 있으므로 모두 나와야 한다. */
	private void creativeTab() {
		this.command("gamemode creative @a");
		this.context.waitTicks(5);
		this.context.getInput().pressKey(options -> options.keyInventory);
		this.context.waitForScreen(CreativeModeInventoryScreen.class);
		this.context.runOnClient(client -> {
			CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(BountifulCooking.id("cooking"));
			check(((CreativeModeInventoryScreen)client.gui.screen()).setSelectedTab(tab), "요리 목록을 고르지 못했다");
			check(tab.contains(new ItemStack(BountifulCooking.SPROUT_POT)), "시루가 목록에 없다");
			BountifulCooking.SPROUTS.forEach(sprout -> check(tab.contains(new ItemStack(sprout)), sprout + "가 목록에 없다"));
		});
		// 시루가 보이는 줄까지 내린다
		this.context.runOnClient(client -> {
			int row = 0;
			while (client.player.containerMenu.slots.stream().noneMatch(slot -> slot.getItem().is(BountifulCooking.SPROUT_POT.asItem()))) {
				check(row++ < 20, "목록을 내려도 시루가 없다");
				client.gui.screen().mouseScrolled(client.gui.screen().width / 2.0, client.gui.screen().height / 2.0, 0, -1);
			}
		});
		this.context.waitTicks(3);
		this.context.takeScreenshot("1-creative-tab");
		this.context.setScreen(() -> null);
		this.command("gamemode survival @a");
		this.context.waitTicks(5);
	}

	/** 도구 10가지를 한 줄로 놓는다. 불이 필요한 것은 모닥불 위에 올린다. */
	private void blocks() {
		this.command("clear @a");
		this.server.runOnServer(s -> {
			Level level = s.overworld();
			int x = 0;
			for (Tool tool : Tool.values()) {
				BlockPos pos = new BlockPos(x, GROUND, -4);
				if (tool.needsFire) {
					level.setBlockAndUpdate(pos, Blocks.CAMPFIRE.defaultBlockState());
					pos = pos.above();
				}
				level.setBlockAndUpdate(pos, tool(tool));
				x += 2;
			}
			level.setBlockAndUpdate(new BlockPos(x, GROUND, -4), tool(Tool.OVEN).setValue(KitchenBlock.LIT, true));
		});
		this.look("2-blocks", new Vec3(9.5, GROUND + 3.2, 4.5), new Vec3(9.5, GROUND + 0.6, -3.5));
		this.look("2-blocks-left", new Vec3(3.0, GROUND + 2.4, -0.4), new Vec3(3.5, GROUND + 0.7, -3.5));
		this.look("2-blocks-right", new Vec3(13.0, GROUND + 2.4, -0.4), new Vec3(13.0, GROUND + 0.6, -3.5));
		this.look("2-blocks-back", new Vec3(7.0, GROUND + 3.0, -8.5), new Vec3(8.0, GROUND + 0.6, -3.5));
		this.command("fill -1 -60 -5 20 -58 -3 air");
	}

	/** 시루에서 기르는 것마다 한 줄씩, 앞으로 올수록 자란 것을 놓는다. 오른쪽 끝은 빈 시루다. */
	private void sproutPots() {
		this.command("clear @a");
		this.server.runOnServer(s -> {
			for (SproutPotBlock.Seed seed : SproutPotBlock.Seed.values()) {
				for (int growth = 0; growth <= (seed == SproutPotBlock.Seed.NONE ? 0 : SproutPotBlock.GROWN); growth++) {
					s.overworld().setBlockAndUpdate(new BlockPos(seed == SproutPotBlock.Seed.NONE ? 5 : seed.ordinal() - 1, GROUND, -5 + growth),
						BountifulCooking.SPROUT_POT.defaultBlockState().setValue(SproutPotBlock.SEED, seed).setValue(SproutPotBlock.GROWTH, growth));
				}
			}
			player(s).getInventory().setItem(0, new ItemStack(BountifulCooking.SPROUT_POT));
			for (int i = 0; i < BountifulCooking.SPROUTS.size(); i++) {
				player(s).getInventory().setItem(i + 1, new ItemStack(BountifulCooking.SPROUTS.get(i)));
			}
		});
		this.look("2-sprouts", new Vec3(3, GROUND + 3.6, 1), new Vec3(3, GROUND + 0.3, -3));
		this.command("fill -1 -60 -6 6 -58 -1 air");
	}

	/** 염전이 마르는 순서를 놓고, 그 뒤에 암염과 대나무 곁의 죽순을 놓는다. */
	private void saltAndShoots() {
		this.command("clear @a");
		this.server.runOnServer(s -> {
			Level level = s.overworld();
			for (int stage : SaltPanBlock.STAGE.getPossibleValues()) {
				level.setBlockAndUpdate(new BlockPos(stage, GROUND, -2), BountifulCooking.SALT_PAN.defaultBlockState().setValue(SaltPanBlock.STAGE, stage));
			}
			level.setBlockAndUpdate(new BlockPos(0, GROUND, -4), BountifulCooking.ROCK_SALT.defaultBlockState());
			level.setBlockAndUpdate(new BlockPos(0, GROUND + 1, -4), BountifulCooking.SALT_BLOCK.defaultBlockState());
			for (int y = 0; y < 5; y++) {
				level.setBlockAndUpdate(new BlockPos(3, GROUND + y, -4), Blocks.BAMBOO.defaultBlockState());
			}
			level.setBlockAndUpdate(new BlockPos(2, GROUND, -4), BountifulCooking.BAMBOO_SHOOT.defaultBlockState());
			level.setBlockAndUpdate(new BlockPos(4, GROUND, -3), BountifulCooking.BAMBOO_SHOOT.defaultBlockState());
		});
		this.look("2-salt", new Vec3(2.5, GROUND + 3, 2), new Vec3(2.5, GROUND + 0.6, -2.5));
		this.command("fill -1 -60 -5 6 -55 -1 air");

		// 밤에도 횃불 빛으로 마르고, 횃불이 없는 쪽은 그대로다. 빈손으로 누르면 소금을 거둔다
		BlockPos lit = new BlockPos(0, GROUND, -2);
		BlockPos dark = new BlockPos(24, GROUND, -2);
		this.command("time set midnight");
		this.server.runOnServer(s -> {
			for (BlockPos pan : List.of(lit, dark)) {
				s.overworld().setBlockAndUpdate(pan, BountifulCooking.SALT_PAN.defaultBlockState().setValue(SaltPanBlock.STAGE, SaltPanBlock.FILLED));
			}
			s.overworld().setBlockAndUpdate(lit.east(), Blocks.TORCH.defaultBlockState());
		});
		this.stand(new Vec3(0.5, GROUND + EYE, 0.2), Vec3.atBottomCenterOf(lit).add(0, 0.1, 0));
		this.context.waitTicks(20);
		this.command("gamerule minecraft:random_tick_speed 1000");
		this.context.waitTicks(100);
		this.command("gamerule minecraft:random_tick_speed 3");
		int[] stages = this.server.computeOnServer(s -> new int[] {s.overworld().getBlockState(lit).getValue(SaltPanBlock.STAGE), s.overworld().getBlockState(dark).getValue(SaltPanBlock.STAGE)});
		check(stages[0] == SaltPanBlock.SALT && stages[1] == SaltPanBlock.FILLED, "밤에는 횃불 곁의 염전만 말라야 한다: " + stages[0] + ", " + stages[1]);
		this.context.takeScreenshot("2-salt-torch");
		this.use();
		this.context.waitTicks(40);
		this.context.takeScreenshot("2-salt-taken");
		int salt = this.server.computeOnServer(s -> player(s).getInventory().countItem(food("salt")) + s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(lit).inflate(3), entity -> entity.getItem().is(food("salt"))).stream().mapToInt(entity -> entity.getItem().getCount()).sum());
		check(salt >= 1 && salt <= 3, "소금 1~3개가 나와야 한다: " + salt);
		this.command("time set noon");
		this.command("fill -1 -60 -3 25 -58 -1 air");
	}

	/** 도축칼을 들고 동물을 실제로 때려잡아 무엇이 떨어지는지 본다. */
	private void butchering() {
		this.command("clear @a");
		this.command("time set noon");
		this.command("kill @e[type=item]");
		BlockPos spot = new BlockPos(0, GROUND, -2);
		List<Item> cuts = new ArrayList<>();
		for (String animal : List.of("cow", "pig", "chicken", "sheep")) {
			this.stand(new Vec3(0.5, GROUND + EYE, 0.6), Vec3.atBottomCenterOf(spot).add(0, 0.5, 0));
			this.hold(new ItemStack(BountifulCooking.BUTCHER_KNIFE));
			this.command("summon minecraft:%s 0.5 %d -1.5 {NoAI:1b,Tags:[butcher]}".formatted(animal, GROUND));
			this.context.waitTicks(20);
			this.context.takeScreenshot("2-butcher-" + animal + "-alive");
			int hits = 0;
			while (this.server.computeOnServer(s -> !s.overworld().getEntitiesOfClass(Mob.class, new AABB(spot).inflate(6), mob -> mob.isAlive()).isEmpty())) {
				check(hits++ < 20, animal + "이 스무 번을 때려도 죽지 않는다");
				this.context.getInput().pressKey(options -> options.keyAttack);
				this.context.waitTicks(16);
			}
			this.context.waitTicks(25);
			this.context.takeScreenshot("2-butcher-" + animal + "-drops");
			List<ItemStack> drops = this.server.computeOnServer(s -> {
				List<ItemStack> found = new ArrayList<>();
				s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(spot).inflate(6)).forEach(entity -> found.add(entity.getItem().copy()));
				player(s).getInventory().getNonEquipmentItems().stream().filter(stack -> !stack.isEmpty() && !stack.is(BountifulCooking.BUTCHER_KNIFE)).forEach(stack -> found.add(stack.copy()));
				return found;
			});
			System.out.println("[cooking-look] " + animal + " " + hits + "번 때림: " + drops.stream().map(stack -> stack.getHoverName().getString() + " " + stack.getCount()).toList());
			drops.stream().map(ItemStack::getItem).filter(BountifulCooking.GATHERED::contains).forEach(cuts::add);
			this.command("kill @e[type=item]");
			this.command("clear @a");
		}
		check(!cuts.isEmpty(), "도축칼로 네 마리를 잡으면 고기 부위가 하나는 나와야 한다");
	}

	/** 다 자란 대나무 곁에 죽순이 저절로 날 때까지 시간을 빨리 돌리고, 손으로 캔다. */
	private void risingShoots() {
		this.command("clear @a");
		this.command("time set noon");
		BlockPos bamboo = new BlockPos(0, GROUND, -3);
		this.server.runOnServer(s -> {
			for (int y = 0; y < 8; y++) {
				s.overworld().setBlockAndUpdate(bamboo.above(y), Blocks.BAMBOO.defaultBlockState().setValue(BambooStalkBlock.STAGE, y == 7 ? BambooStalkBlock.STAGE_DONE_GROWING : 0));
			}
		});
		this.look("2-shoot-before", new Vec3(0.5, GROUND + 2.5, 2), Vec3.atCenterOf(bamboo));
		this.command("gamerule minecraft:random_tick_speed 200");
		BlockPos shoot = null;
		for (int wait = 0; wait < 100 && shoot == null; wait++) {
			this.context.waitTicks(4);
			shoot = this.server.computeOnServer(s -> BlockPos.betweenClosedStream(bamboo.offset(-2, -1, -2), bamboo.offset(2, 1, 2)).map(BlockPos::immutable)
				.filter(pos -> s.overworld().getBlockState(pos).is(BountifulCooking.BAMBOO_SHOOT)).findFirst().orElse(null));
		}
		this.command("gamerule minecraft:random_tick_speed 0");
		check(shoot != null, "다 자란 대나무 곁에 죽순이 나야 한다");
		System.out.println("[cooking-look] 죽순이 난 자리 " + shoot);
		this.look("2-shoot-risen", new Vec3(0.5, GROUND + 2.5, 2), Vec3.atCenterOf(bamboo));
		// 대나무가 없는 쪽에 서서 캔다
		Vec3 target = Vec3.atBottomCenterOf(shoot).add(0, 0.3, 0);
		double side = shoot.getX() == bamboo.getX() ? 0 : Math.signum(shoot.getX() - bamboo.getX());
		double front = shoot.getZ() > bamboo.getZ() || side == 0 && shoot.getZ() == bamboo.getZ() ? 1 : shoot.getZ() < bamboo.getZ() ? -1 : 0;
		this.stand(target.add(side * 1.4, EYE - 0.3, front * 1.4), target);
		this.context.takeScreenshot("2-shoot-near");
		this.context.getInput().holdKeyFor(options -> options.keyAttack, 60);
		this.context.waitTicks(30);
		this.context.takeScreenshot("2-shoot-taken");
		BlockPos at = shoot;
		int taken = this.server.computeOnServer(s -> player(s).getInventory().countItem(BountifulCooking.ingredient("bamboo_shoot"))
			+ s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(3), entity -> entity.getItem().is(BountifulCooking.ingredient("bamboo_shoot"))).size());
		System.out.println("[cooking-look] 캔 죽순 " + taken);
		check(taken >= 1, "죽순을 손으로 캐면 죽순이 나와야 한다");
		this.command("gamerule minecraft:random_tick_speed 3");
		this.command("fill -4 -60 -7 4 -50 1 air");
	}

	/** 요리책의 재료 이름이 어떤 것이든 두 줄 안에 들어가는지 센다. */
	private void ingredientNames(final int width) {
		this.context.runOnClient(client -> {
			int wrapped = 0;
			for (RecipeHolder<CookingRecipe> holder : client.level.recipeAccess().getSynchronizedRecipes().getAllOfType(BountifulCooking.COOKING)) {
				for (Ingredient ingredient : holder.value().ingredients()) {
					int others = (int)ingredient.items().count() - 1;
					for (var item : ingredient.items().toList()) {
						Component name = new ItemStack(item).getHoverName();
						Component shown = others > 0 ? Component.translatable("gui.thousand_dishes.any_of", name, others) : name;
						int lines = client.font.split(shown, others > 0 ? width : width - 8).size();
						check(lines <= 2, "재료 이름이 두 줄을 넘는다: " + shown.getString());
						wrapped += lines - 1;
					}
				}
			}
			System.out.println("[cooking-look] 두 줄이 되는 재료 이름 " + wrapped + "개, 두 줄을 넘는 것은 없음");
		});
	}

	/** 가까운 바다에서 소금 블록이 가장 많이 모인 곳을 찾아 물 위, 물속, 잘라 낸 단면으로 본다. */
	private void saltVein() {
		BlockPos core = this.server.computeOnServer(s -> {
			ServerLevel level = s.overworld();
			BlockPos sea = level.findClosestBiome3d(biome -> biome.is(BiomeTags.IS_DEEP_OCEAN), BlockPos.ZERO, 6400, 64, 64).getFirst();
			BlockPos best = null;
			int most = 0;
			for (int x = -7; x <= 7; x++) {
				for (int z = -7; z <= 7; z++) {
					ChunkPos chunk = new ChunkPos((sea.getX() >> 4) + x, (sea.getZ() >> 4) + z);
					level.getChunk(chunk.x(), chunk.z());
					List<BlockPos> salt = new ArrayList<>();
					BlockPos.betweenClosed(chunk.getBlockAt(0, 0, 0), chunk.getBlockAt(15, 62, 15)).forEach(pos -> {
						if (level.getBlockState(pos).is(BountifulCooking.SALT_BLOCK)) {
							salt.add(pos.immutable());
						}
					});
					if (salt.size() > most) {
						most = salt.size();
						best = new BlockPos(
							(int)salt.stream().mapToInt(BlockPos::getX).average().orElseThrow(), (int)salt.stream().mapToInt(BlockPos::getY).average().orElseThrow(),
							(int)salt.stream().mapToInt(BlockPos::getZ).average().orElseThrow()
						);
					}
				}
			}
			System.out.println("[cooking-look] 소금 블록이 가장 많은 청크 " + most + "개, " + best);
			return best;
		});
		check(core != null, "광맥 가운데에 소금 블록이 있어야 한다");
		this.command("effect give @a minecraft:night_vision infinite 0 true");
		Vec3 target = Vec3.atCenterOf(core).add(0, 3, 0);
		this.look("c-vein-above", new Vec3(target.x, 72, target.z + 6), target);
		this.context.waitTicks(100);
		this.look("c-vein-above", new Vec3(target.x, 72, target.z + 6), target);
		this.look("c-vein-water", target.add(6, 9, 11), target);
		// 켈프와 해초를 걷고 보고, 물이 흐르지 않게 멈춘 뒤 앞쪽 절반을 들어내 속을 본다
		for (String plant : List.of("kelp", "kelp_plant", "seagrass", "tall_seagrass")) {
			this.command("fill %d %d %d %d %d %d water replace %s".formatted(core.getX() - 20, core.getY() - 2, core.getZ() - 12, core.getX() + 20, core.getY() + 16, core.getZ() + 20, plant));
		}
		this.look("c-vein-bare", target.add(6, 9, 11), target);
		this.command("tick freeze");
		for (int y = core.getY() - 9; y <= core.getY() + 26; y += 12) {
			this.command("fill %d %d %d %d %d %d air".formatted(core.getX() - 20, y, core.getZ() + 1, core.getX() + 20, y + 11, core.getZ() + 26));
		}
		this.context.waitTicks(20);
		Vec3 middle = Vec3.atCenterOf(core);
		this.look("c-vein-cut", middle.add(0, 5, 15), middle);
		this.look("c-vein-cut-near", middle.add(2, 2, 7), middle);
		this.command("tick unfreeze");
	}

	/** 사람이 하듯 재료를 올리고 칼로 썰고, 프라이팬에 볶는다. */
	private void handTools() {
		BlockPos board = new BlockPos(0, GROUND, -2);
		BlockPos pan = new BlockPos(3, GROUND + 1, -2);
		this.server.runOnServer(s -> {
			s.overworld().setBlockAndUpdate(board, tool(Tool.CUTTING_BOARD));
			s.overworld().setBlockAndUpdate(pan.below(), Blocks.CAMPFIRE.defaultBlockState());
			s.overworld().setBlockAndUpdate(pan, tool(Tool.FRYING_PAN));
		});
		this.stand(new Vec3(0.5, GROUND + EYE, 0.2), Vec3.atBottomCenterOf(board).add(0, 0.05, 0));
		for (Item item : List.of(Items.SWEET_BERRIES, Items.APPLE, Items.HONEY_BOTTLE)) {
			this.hold(new ItemStack(item));
			this.use();
		}
		this.context.waitTicks(5);
		this.look("3-board-full", new Vec3(0.5, GROUND + 1.7, -0.6), new Vec3(0.5, GROUND, -1.6));
		this.stand(new Vec3(0.5, GROUND + EYE, 0.2), Vec3.atBottomCenterOf(board).add(0, 0.05, 0));
		this.hold(new ItemStack(BountifulCooking.KITCHEN_KNIFE));
		for (int i = 0; i < HandToolBlockEntity.CUTS; i++) {
			this.use();
		}
		this.context.takeScreenshot("3-board-done");
		// 다 썬 요리는 도마 옆으로 튀어나온다
		check(this.items(board).stream().allMatch(ItemStack::isEmpty), "다 썰면 도마가 비어야 한다: " + this.items(board));
		boolean dropped = this.server.computeOnServer(s -> !s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(board).inflate(3), entity -> entity.getItem().is(food("fruit_salad"))).isEmpty());
		check(dropped || this.count(food("fruit_salad")) == 1, "과일 샐러드가 나와야 한다");

		// 밀가루는 칼 없이 빈손으로 반죽한다
		this.command("clear @a");
		this.hold(new ItemStack(food("wheat_flour")));
		this.use();
		this.context.takeScreenshot("3-board-flour");
		for (int i = 0; i < HandToolBlockEntity.CUTS; i++) {
			check(!this.items(board).stream().allMatch(ItemStack::isEmpty), "세 번 눌러야 반죽이 되어야 한다");
			this.use();
		}
		this.context.takeScreenshot("3-board-dough");
		boolean kneaded = this.server.computeOnServer(s -> !s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(board).inflate(3), entity -> entity.getItem().is(food("dough"))).isEmpty());
		check(kneaded || this.count(food("dough")) == 1, "반죽이 나와야 한다");

		this.stand(new Vec3(3.5, GROUND + EYE, 0.4), Vec3.atBottomCenterOf(pan).add(0, 0.05, 0));
		for (Item item : List.of(food("sausage"), food("ketchup"), food("curry_powder"))) {
			this.hold(new ItemStack(item));
			this.use();
		}
		this.hold(ItemStack.EMPTY);
		this.use();
		this.context.waitTicks(30);
		this.look("3-pan-frying", new Vec3(3.5, GROUND + 2.6, -0.4), new Vec3(3.5, GROUND + 1, -1.6));
		this.context.waitTicks(140);
		check(this.items(pan).stream().anyMatch(stack -> stack.is(food("currywurst"))), "커리부어스트가 되어야 한다: " + this.items(pan));
		this.look("3-pan-done", new Vec3(3.5, GROUND + 2.6, -0.4), new Vec3(3.5, GROUND + 1, -1.6));
		this.context.waitTicks(HandToolBlockEntity.BURNS_AFTER + 20);
		check(this.items(pan).stream().anyMatch(stack -> stack.is(BountifulCooking.BURNT_FOOD)), "오래 두면 타야 한다: " + this.items(pan));

		// 다섯 가지 재료를 차례로 넣어 잡채를 볶는다
		this.server.runOnServer(s -> {
			s.overworld().setBlockAndUpdate(pan, Blocks.AIR.defaultBlockState());
			s.overworld().setBlockAndUpdate(pan, tool(Tool.FRYING_PAN));
		});
		this.stand(new Vec3(3.5, GROUND + EYE, 0.4), Vec3.atBottomCenterOf(pan).add(0, 0.05, 0));
		for (Item item : List.of(food("glass_noodles"), crop("garden_patch:spinach"), crop("fungi_folk:wood_ear"), Items.CARROT, food("soy_sauce"))) {
			this.hold(new ItemStack(item));
			this.use();
		}
		this.hold(ItemStack.EMPTY);
		this.use();
		this.context.waitTicks(30);
		this.look("3-pan-japchae", new Vec3(3.5, GROUND + 2.6, -0.4), new Vec3(3.5, GROUND + 1, -1.6));
		this.context.waitTicks(140);
		check(this.items(pan).stream().anyMatch(stack -> stack.is(food("japchae"))), "잡채가 되어야 한다: " + this.items(pan));
		this.look("3-pan-japchae-done", new Vec3(3.5, GROUND + 2.6, -0.4), new Vec3(3.5, GROUND + 1, -1.6));
		this.command("fill -1 -60 -3 5 -58 -1 air");
	}

	private void cookbook() {
		this.command("clear @a");
		this.stand(new Vec3(0.5, GROUND + EYE, 0.5), new Vec3(0.5, GROUND + EYE, -10));
		this.give(Items.POTATO, food("cheese"), food("white_sauce"), Items.MILK_BUCKET, Items.EGG);
		this.hold(new ItemStack(BountifulCooking.COOKBOOK));
		this.use();
		check(this.screenName().equals("CookbookScreen"), "요리책이 열려야 하는데 " + this.screenName());
		this.context.getInput().setCursorPos(2, 2);
		this.context.waitTicks(3);
		this.context.takeScreenshot("4-book");
		this.clickBook(60, 63);
		this.context.getInput().setCursorPos(2, 2);
		this.context.waitTicks(2);
		this.context.takeScreenshot("4-book-ready-dish");
		for (String name : new String[] {"패션프루트", "통닭구이", "삼계탕", "똠얌", "블러디 메리", "빵", "쿠키", "케이크", "호박 파이", "토끼 스튜", "물회", "딸기 타르트", "레몬 머랭 파이", "머랭 쿠키", "버섯 피자", "잡채", "당면", "굴소스", "팔보채", "카놀라유", "치즈버거", "하와이안 피자", "라볶이", "분식 모둠", "멸치 육수", "우스터소스", "잔치국수", "나시르막", "팟타이", "로작", "타마린드 주스", "훠궈", "로우자모", "카야 토스트", "프린세스 케이크", "럼 펀치", "반죽"}) {
			this.search(name);
			this.clickBook(60, 63);
			this.context.getInput().setCursorPos(2, 2);
			this.context.waitTicks(2);
			this.context.takeScreenshot("4-book-" + name.replace(' ', '_'));
		}
		this.ingredientNames(121);
		// 나라 단추를 누르고 목록에서 고르면 그 나라 요리만 남는다. 줄은 전체, 한식, 일식 차례다
		this.search("");
		this.clickBook(60, 44);
		this.context.takeScreenshot("4-book-countries");
		this.clickBook(60, 54 + 14 * 2 + 7);
		this.clickBook(60, 63);
		this.context.takeScreenshot("4-book-japanese");
		this.press("나라: 일식");
		this.clickBook(60, 54 + 14 * 3 + 7);
		this.search("탕후루");
		this.clickBook(60, 63);
		this.context.takeScreenshot("4-book-chinese");
		this.search("짜장면");
		this.context.takeScreenshot("4-book-chinese-without-korean");
		this.search("");
		this.press("나라: 중화 요리");
		this.scrollCountries("4-book-countries");
		this.clickBook(60, 54 + 7);
		this.search("반죽");
		this.clickBook(60, 63);
		// 재료의 첫 줄(반죽)을 누르면 그 재료의 만드는 법으로 넘어간다
		this.clickBook(200, 98);
		this.context.takeScreenshot("4-book-ingredient");
		this.press("뒤로");
		this.search("없는요리");
		this.context.takeScreenshot("4-book-nothing");
	}

	private void machines() {
		BlockPos pos = new BlockPos(0, GROUND + 1, -2);
		this.stand(new Vec3(0.5, GROUND + EYE, 0.6), Vec3.atCenterOf(pos).add(0, -0.2, 0));
		for (Tool tool : Tool.values()) {
			if (!tool.hasScreen) {
				continue;
			}
			this.server.runOnServer(s -> {
				player(s).getInventory().clearContent();
				s.overworld().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
				s.overworld().setBlockAndUpdate(pos.below(), (tool.needsFire ? Blocks.CAMPFIRE : Blocks.STONE).defaultBlockState());
				s.overworld().setBlockAndUpdate(pos, tool(tool));
			});
			this.context.waitTicks(5);
			this.use();
			check(this.screenName().equals("MachineScreen"), tool + " 화면이 열려야 하는데 " + this.screenName());
			this.context.getInput().setCursorPos(2, 2);
			this.context.waitTicks(3);
			this.context.takeScreenshot("5-" + tool.getSerializedName());
			this.context.setScreen(() -> null);
			this.context.waitTicks(3);
		}

		// 냄비: 책 단추로 목록을 열고 요리를 눌러 재료를 채운 뒤 조리한다
		this.server.runOnServer(s -> {
			s.overworld().setBlockAndUpdate(pos.below(), Blocks.CAMPFIRE.defaultBlockState());
			s.overworld().setBlockAndUpdate(pos, tool(Tool.COOKING_POT));
		});
		this.give(Items.COCOA_BEANS, Items.SUGAR, Items.MILK_BUCKET, Items.EGG, Items.BEEF);
		this.use();
		this.press("요리법");
		this.context.getInput().setCursorPos(2, 2);
		this.context.waitTicks(3);
		this.context.takeScreenshot("6-pot-book");
		this.search("스튜");
		this.context.takeScreenshot("6-pot-stews");
		this.search("초콜릿");
		this.clickList(0);
		check(this.menuHas(Items.COCOA_BEANS), "목록에서 누르면 재료가 채워져야 한다");
		this.press("시작");
		this.context.getInput().setCursorPos(2, 2);
		this.context.waitTicks(110);
		this.context.takeScreenshot("6-pot-cooking");
		this.context.waitTicks(110);
		check(this.menuHas(food("chocolate")), "초콜릿이 나와야 한다");
		this.context.takeScreenshot("6-pot-done");
		this.search("삼계탕");
		this.clickList(0);
		this.context.getInput().setCursorPos(2, 2);
		this.context.waitTicks(3);
		this.context.takeScreenshot("6-pot-missing");
		this.context.setScreen(() -> null);
		this.context.waitTicks(3);

		// 튀김기: 기름을 붓고 감자를 튀겨 폐식용유가 나올 때까지 본다
		this.server.runOnServer(s -> {
			player(s).getInventory().clearContent();
			s.overworld().setBlockAndUpdate(pos, tool(Tool.FRYER));
			((MachineBlockEntity)s.overworld().getBlockEntity(pos)).setItem(0, new ItemStack(Items.POTATO, 9));
		});
		this.context.waitTicks(3);
		this.use();
		this.context.getInput().setCursorPos(2, 2);
		this.context.waitTicks(3);
		this.context.takeScreenshot("6-fryer-no-oil");
		this.server.runOnServer(s -> ((MachineBlockEntity)s.overworld().getBlockEntity(pos)).setItem(MachineBlockEntity.FUEL, new ItemStack(food("canola_oil"), 2)));
		this.press("시작");
		this.context.getInput().setCursorPos(2, 2);
		this.context.waitTicks(400);
		this.context.takeScreenshot("6-fryer-cooking");
		this.context.setScreen(() -> null);
		this.look("6-fryer-block", new Vec3(1.8, GROUND + 2.9, -0.4), Vec3.atCenterOf(pos));
		this.context.waitTicks(900);
		this.stand(new Vec3(0.5, GROUND + EYE, 0.6), Vec3.atCenterOf(pos).add(0, -0.2, 0));
		this.use();
		this.context.getInput().setCursorPos(2, 2);
		this.context.waitTicks(3);
		this.context.takeScreenshot("6-fryer-used-oil");
		check(this.menuHas(food("french_fries")) && this.context.computeOnClient(client -> client.player.containerMenu.slots.stream().anyMatch(slot -> slot.getItem().is(BountifulCooking.USED_OIL))), "감자튀김과 폐식용유가 나와야 한다");
		this.context.setScreen(() -> null);

		// 오븐: 연료를 넣고 피자를 굽는다
		this.server.runOnServer(s -> {
			player(s).getInventory().clearContent();
			s.overworld().setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
			s.overworld().setBlockAndUpdate(pos, tool(Tool.OVEN));
			MachineBlockEntity oven = (MachineBlockEntity)s.overworld().getBlockEntity(pos);
			oven.setItem(0, new ItemStack(food("dough"), 3));
			oven.setItem(1, new ItemStack(Items.RED_MUSHROOM, 3));
			oven.setItem(2, new ItemStack(food("cheese"), 3));
			oven.setItem(MachineBlockEntity.FUEL, new ItemStack(Items.COAL, 4));
		});
		this.context.waitTicks(3);
		this.use();
		this.press("시작");
		this.context.getInput().setCursorPos(2, 2);
		this.context.waitTicks(300);
		this.context.takeScreenshot("6-oven-cooking");
		this.press("고정");
		this.context.waitTicks(3);
		this.context.takeScreenshot("6-oven-pinned");
		// 목록은 다음에 열 때도 그대로이므로 다시 닫는다
		this.press("요리법");
		this.context.takeScreenshot("6-oven-no-book");
		this.context.setScreen(() -> null);
		this.look("6-oven-lit", new Vec3(1.6, GROUND + 2.2, 0.2), Vec3.atCenterOf(pos));
		this.command("fill -1 -60 -3 1 -58 -1 air");
	}

	/** 낚시 모드의 해산물로 만드는 요리를 모두 늘어놓고, 도구 네 가지로 하나씩 만든다. */
	private void seafood() {
		List<Item> dishes = BountifulCooking.FOODS.entrySet().stream()
			.filter(entry -> entry.getKey().isDish() && entry.getKey().needs().stream().anyMatch(anyOf -> anyOf.equals(List.of("bountiful_seas"))))
			.map(entry -> (Item)entry.getValue()).toList();
		for (int page = 0; page * PER_PAGE < dishes.size(); page++) {
			List<Item> shown = dishes.subList(page * PER_PAGE, Math.min((page + 1) * PER_PAGE, dishes.size()));
			this.server.runOnServer(s -> {
				player(s).getInventory().clearContent();
				for (int i = 0; i < shown.size(); i++) {
					player(s).getInventory().setItem(i, new ItemStack(shown.get(i)));
				}
			});
			this.context.waitTicks(5);
			this.context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
			this.context.getInput().setCursorPos(2, 2);
			this.context.waitTicks(3);
			this.context.takeScreenshot("c-dishes-" + page);
			this.context.setScreen(() -> null);
		}
		this.server.runOnServer(s -> {
			player(s).getInventory().clearContent();
			player(s).getInventory().setItem(20, new ItemStack(food("steamed_snow_crab")));
		});
		this.context.waitTicks(5);
		this.context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		this.hoverSlot(stack -> stack.is(food("steamed_snow_crab")));
		this.context.takeScreenshot("c-tooltip");
		this.context.setScreen(() -> null);

		// 도마와 프라이팬
		BlockPos board = new BlockPos(0, GROUND, -2);
		BlockPos pan = new BlockPos(3, GROUND + 1, -2);
		this.command("kill @e[type=item]");
		this.command("clear @a");
		this.server.runOnServer(s -> {
			s.overworld().setBlockAndUpdate(board, tool(Tool.CUTTING_BOARD));
			s.overworld().setBlockAndUpdate(pan.below(), Blocks.CAMPFIRE.defaultBlockState());
			s.overworld().setBlockAndUpdate(pan, tool(Tool.FRYING_PAN));
		});
		this.stand(new Vec3(0.5, GROUND + EYE, 0.2), Vec3.atBottomCenterOf(board).add(0, 0.05, 0));
		for (Item item : List.of(food("cooked_rice"), fish("sea_urchin"), food("vinegar"), Items.DRIED_KELP)) {
			this.hold(new ItemStack(item));
			this.use();
		}
		this.context.waitTicks(5);
		this.look("c-board", new Vec3(0.5, GROUND + 1.7, -0.6), new Vec3(0.5, GROUND, -1.6));
		this.stand(new Vec3(0.5, GROUND + EYE, 0.2), Vec3.atBottomCenterOf(board).add(0, 0.05, 0));
		this.hold(new ItemStack(BountifulCooking.KITCHEN_KNIFE));
		for (int i = 0; i < HandToolBlockEntity.CUTS; i++) {
			this.use();
		}
		boolean dropped = this.server.computeOnServer(s -> !s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(board).inflate(3), entity -> entity.getItem().is(food("sea_urchin_sushi"))).isEmpty());
		check(dropped || this.count(food("sea_urchin_sushi")) == 1, "성게 군함말이가 나와야 한다");

		this.stand(new Vec3(3.5, GROUND + EYE, 0.4), Vec3.atBottomCenterOf(pan).add(0, 0.05, 0));
		for (Item item : List.of(fish("oyster"), Items.EGG, food("wheat_flour"), food("cooking_oil"))) {
			this.hold(new ItemStack(item));
			this.use();
		}
		this.hold(ItemStack.EMPTY);
		this.use();
		this.context.waitTicks(30);
		this.look("c-pan-frying", new Vec3(3.5, GROUND + 2.6, -0.4), new Vec3(3.5, GROUND + 1, -1.6));
		this.context.waitTicks(140);
		check(this.items(pan).stream().anyMatch(stack -> stack.is(food("oyster_jeon"))), "굴전이 되어야 한다: " + this.items(pan));
		this.look("c-pan-done", new Vec3(3.5, GROUND + 2.6, -0.4), new Vec3(3.5, GROUND + 1, -1.6));
		this.command("fill -1 -60 -3 5 -58 -1 air");
		this.command("kill @e[type=item]");

		// 냄비: 게 묶음에는 대게도 들어간다
		BlockPos pos = new BlockPos(0, GROUND + 1, -2);
		this.stand(new Vec3(0.5, GROUND + EYE, 0.6), Vec3.atCenterOf(pos).add(0, -0.2, 0));
		this.command("clear @a");
		this.server.runOnServer(s -> {
			s.overworld().setBlockAndUpdate(pos.below(), Blocks.CAMPFIRE.defaultBlockState());
			s.overworld().setBlockAndUpdate(pos, tool(Tool.COOKING_POT));
		});
		this.give(fish("snow_crab"), BuiltInRegistries.ITEM.getValue(Identifier.parse("gain_grains:corn")), Items.EGG, food("starch"));
		this.use();
		this.press("요리법");
		this.search("게살 옥수수");
		this.clickList(0);
		check(this.menuHas(fish("snow_crab")), "목록에서 누르면 대게가 채워져야 한다");
		this.press("시작");
		this.context.getInput().setCursorPos(2, 2);
		this.context.waitTicks(100);
		this.context.takeScreenshot("c-pot-cooking");
		this.context.waitTicks(120);
		check(this.menuHas(food("crab_corn_soup")), "게살 옥수수 수프가 나와야 한다");
		this.context.takeScreenshot("c-pot-done");
		this.press("요리법");
		this.context.setScreen(() -> null);
		this.command("fill -1 -60 -3 1 -58 -1 air");

		// 요리책
		this.command("clear @a");
		this.stand(new Vec3(0.5, GROUND + EYE, 0.5), new Vec3(0.5, GROUND + EYE, -10));
		this.hold(new ItemStack(BountifulCooking.COOKBOOK));
		this.use();
		for (String name : new String[] {"대게찜", "게 마살라", "바닷가재 테르미도르", "케랄라식", "불도장", "해물파전"}) {
			this.search(name);
			this.clickBook(60, 63);
			this.context.getInput().setCursorPos(2, 2);
			this.context.waitTicks(2);
			this.context.takeScreenshot("c-book-" + name.replace(' ', '_'));
		}
		this.context.setScreen(() -> null);
		this.command("clear @a");
	}

	private static Item fish(final String id) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse("bountiful_seas:" + id));
	}

	private void tipsy() {
		this.command("clear @a");
		this.command("give @a " + BountifulCooking.ID + ":beer 3");
		this.command("effect give @a " + BountifulCooking.ID + ":tipsy 60");
		this.stand(new Vec3(0.5, GROUND + EYE, 0.5), new Vec3(0.5, GROUND + EYE, -10));
		this.context.waitTicks(5);
		this.context.takeScreenshot("7-tipsy-hud");
		this.context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
		this.hoverSlot(stack -> stack.is(food("beer")));
		this.context.takeScreenshot("7-tipsy-inventory");
		this.command("effect clear @a");
	}

	/** 마을 종류마다의 식당을 나란히 놓고 밖과 안을 본다. */
	private void restaurants() {
		int z = 40;
		for (String village : List.of("plains", "desert", "savanna", "taiga", "snowy")) {
			this.command("tp @a 5 -50 " + (z + 4));
			this.context.waitTicks(5);
			this.command("place template " + BountifulCooking.ID + ":village/" + village + "/restaurant 0 " + GROUND + " " + z);
			this.command("fill 0 " + GROUND + " " + z + " 11 " + (GROUND + 2) + " " + (z + 9) + " air replace jigsaw");
			this.look("8-" + village + "-outside", new Vec3(-7.0, GROUND + 6.0, z - 3.0), new Vec3(4.0, GROUND + 2.0, z + 5.0));
			this.look("8-" + village + "-front", new Vec3(-6.5, GROUND + 2.5, z + 4.5), new Vec3(4.0, GROUND + 2.5, z + 4.5));
			this.look("8-" + village + "-inside", new Vec3(2.3, GROUND + 3.6, z + 2.4), new Vec3(8.5, GROUND + 1.2, z + 5.6));
			this.look("8-" + village + "-kitchen", new Vec3(5.2, GROUND + 3.4, z + 6.5), new Vec3(9.0, GROUND + 1.4, z + 3.0));
			z += 20;
		}
	}

	private void cook() {
		this.command("kill @e[type=!player]");
		this.command("clear @a");
		int x = 0;
		for (String kind : List.of("plains", "desert", "savanna", "taiga", "snow", "jungle", "swamp")) {
			this.command("summon villager %s %s -4 {NoAI:1b,Rotation:[0f,0f],VillagerData:{type:\"minecraft:%s\",profession:\"%s:cook\",level:%s}}".formatted(x + 0.5, GROUND, kind, BountifulCooking.ID, 1 + x % 5));
			x++;
		}
		this.command("summon zombie_villager %s %s -4 {NoAI:1b,Rotation:[0f,0f],VillagerData:{type:\"minecraft:plains\",profession:\"%s:cook\",level:3}}".formatted(x + 0.5, GROUND, BountifulCooking.ID));
		this.context.waitTicks(40);
		this.look("9-cooks", new Vec3(4.0, GROUND + 1.9, 0.8), new Vec3(4.0, GROUND + 1.1, -4));
		this.look("9-cook-near", new Vec3(0.9, GROUND + 1.8, -2.3), new Vec3(0.5, GROUND + 1.4, -4));
		this.look("9-cook-back", new Vec3(0.9, GROUND + 1.8, -5.8), new Vec3(0.5, GROUND + 1.4, -4));
		this.command("kill @e[type=zombie_villager]");
		this.give(food("fried_egg"));
		this.stand(new Vec3(0.5, GROUND + EYE, -2.2), new Vec3(0.5, GROUND + 1.4, -4));
		this.use();
		this.context.waitTicks(5);
		check(this.screenName().equals("MerchantScreen"), "거래 화면이 열려야 하는데 " + this.screenName());
		this.context.getInput().setCursorPos(2, 2);
		this.context.waitTicks(3);
		this.context.takeScreenshot("9-cook-trades");
		this.context.setScreen(() -> null);
		this.command("kill @e[type=villager]");
	}

	/** 등록증으로 등록소에 연결하고 요리사 둘을 등록해 화면을 연다. Grindset Villager의 클래스 없이 게임 안에서만 한다. */
	private void registry() {
		String villager = "grindset_villager:";
		String money = FabricLoader.getInstance().isModLoaded("currency_reform") ? "currency_reform:silver_coin" : "emerald";
		this.command("clear @a");
		BlockPos pos = new BlockPos(3, GROUND, -2);
		this.command("setblock 3 -60 -2 " + villager + "cook_registry[facing=south]");
		for (int i = 0; i < 2; i++) {
			this.command("summon villager %s %s -2 {NoAI:1b,Rotation:[0f,0f],VillagerData:{type:\"minecraft:plains\",profession:\"%s:cook\",level:%s}}".formatted(i * 1.5 + 0.5, GROUND, BountifulCooking.ID, i * 4 + 1));
		}
		this.context.waitTicks(5);
		this.look("a-registry-block", new Vec3(2.5, GROUND + 2.0, 0.8), new Vec3(2.2, GROUND + 0.8, -2));
		this.command("give @a " + villager + "registration_card");
		this.stand(new Vec3(3.5, GROUND + EYE, 0.4), Vec3.atCenterOf(pos));
		this.use();
		for (int i = 0; i < 2; i++) {
			this.stand(new Vec3(i * 1.5 + 0.5, GROUND + EYE, 0.2), new Vec3(i * 1.5 + 0.5, GROUND + 1.4, -2));
			this.use();
			this.context.waitTicks(3);
			this.context.takeScreenshot("a-registered-" + i);
		}
		this.command("clear @a");
		this.command("give @a " + money + " 20");
		this.server.runOnServer(s -> player(s).getInventory().setSelectedSlot(8));
		this.stand(new Vec3(3.5, GROUND + EYE, 0.4), Vec3.atCenterOf(pos));
		this.use();
		this.context.waitTicks(10);
		check(this.screenName().equals("RegistryScreen"), "등록소 화면이 열려야 하는데 " + this.screenName());
		this.context.getInput().setCursorPos(2, 2);
		this.context.waitTicks(3);
		this.context.takeScreenshot("a-registry-merged");
		this.press("합쳐 보기");
		this.context.takeScreenshot("a-registry-villagers");
		this.context.setScreen(() -> null);
		this.stand(new Vec3(2.0, GROUND + EYE, 0.0), new Vec3(2.0, GROUND + 1.4, -2));
		this.use();
		this.context.waitTicks(5);
		this.context.takeScreenshot("a-cook-coin-trades");
		this.context.setScreen(() -> null);
		this.command("setblock 3 -60 -2 air");
		this.command("kill @e[type=villager]");
	}

	private void english() {
		this.command("clear @a");
		this.stand(new Vec3(0.5, GROUND + EYE, 0.5), new Vec3(0.5, GROUND + EYE, -10));
		this.hold(new ItemStack(BountifulCooking.COOKBOOK));
		this.use();
		for (String name : new String[] {"passion", "roast chicken", "bloody", "lion", "buddha", "hawaiian"}) {
			this.search(name);
			this.clickBook(60, 63);
			this.context.getInput().setCursorPos(2, 2);
			this.context.waitTicks(2);
			this.context.takeScreenshot("b-book-" + name.replace(' ', '_'));
		}
		this.ingredientNames(121);
		this.search("");
		this.clickBook(60, 44);
		this.scrollCountries("b-book-countries");
		this.context.setScreen(() -> null);
		BlockPos pos = new BlockPos(0, GROUND + 1, -2);
		this.server.runOnServer(s -> {
			player(s).getInventory().clearContent();
			s.overworld().setBlockAndUpdate(pos, tool(Tool.COOKING_POT));
		});
		this.stand(new Vec3(0.5, GROUND + EYE, 0.6), Vec3.atCenterOf(pos).add(0, -0.2, 0));
		this.use();
		this.context.getInput().setCursorPos(2, 2);
		this.context.waitTicks(3);
		this.context.takeScreenshot("b-pot");
	}

	// ---- 도우미 ----

	private void language(final String code) {
		this.context.runOnClient(client -> {
			client.getLanguageManager().setSelected(code);
			client.options.languageCode = code;
			client.reloadResourcePacks();
		});
		this.context.waitTicks(5);
		this.context.waitFor(client -> client.gui.overlay() == null);
	}

	/** 남쪽을 앞으로 놓은 도구. */
	private static BlockState tool(final Tool tool) {
		return BountifulCooking.TOOLS.get(tool).defaultBlockState().setValue(KitchenBlock.FACING, Direction.SOUTH);
	}

	private static Item food(final String id) {
		return BountifulCooking.FOODS.entrySet().stream().filter(entry -> entry.getKey().id().equals(id)).findFirst().orElseThrow().getValue();
	}

	private static Item crop(final String id) {
		return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
	}

	/** 눈의 자리와 보는 곳을 정해 구경꾼으로 사진을 찍는다. */
	private void look(final String name, final Vec3 eye, final Vec3 target) {
		this.command("gamemode spectator @a");
		this.face(eye, target);
		this.context.waitTicks(10);
		this.world.getConnection().waitForChunksRender();
		this.context.waitTicks(5);
		this.context.takeScreenshot(name);
	}

	private void stand(final Vec3 eye, final Vec3 target) {
		this.command("gamemode survival @a");
		this.face(eye, target);
		this.context.waitTicks(6);
	}

	private void face(final Vec3 eye, final Vec3 target) {
		Vec3 way = target.subtract(eye);
		double yaw = Math.toDegrees(Mth.atan2(-way.x, way.z));
		double pitch = Math.toDegrees(-Mth.atan2(way.y, way.horizontalDistance()));
		this.command(String.format(Locale.ROOT, "tp @a %.3f %.3f %.3f %.2f %.2f", eye.x, eye.y - EYE, eye.z, yaw, pitch));
	}

	private void command(final String command) {
		this.server.runCommand(command);
	}

	private void hold(final ItemStack stack) {
		this.server.runOnServer(s -> {
			player(s).getInventory().setSelectedSlot(0);
			player(s).getInventory().setItem(0, stack.copy());
		});
		this.context.waitTicks(4);
	}

	/** 첫 칸은 손에 들 것의 자리로 비워 둔다. */
	private void give(final Item... items) {
		this.server.runOnServer(s -> {
			for (int i = 0; i < items.length; i++) {
				player(s).getInventory().setItem(i + 1, new ItemStack(items[i]));
			}
			player(s).getInventory().setSelectedSlot(0);
		});
		this.context.waitTicks(4);
	}

	private void use() {
		this.context.getInput().pressKey(options -> options.keyUse);
		this.context.waitTicks(6);
	}

	private List<ItemStack> items(final BlockPos pos) {
		return this.server.computeOnServer(s -> s.overworld().getBlockEntity(pos) instanceof HandToolBlockEntity entity ? entity.items().stream().map(ItemStack::copy).toList() : List.of());
	}

	private int count(final Item item) {
		return this.context.computeOnClient(client -> client.player.getInventory().countItem(item));
	}

	private boolean menuHas(final Item item) {
		return this.context.computeOnClient(client -> client.player.containerMenu.slots.stream().limit(MachineBlockEntity.SIZE).anyMatch(slot -> slot.getItem().is(item)));
	}

	private String screenName() {
		return this.context.computeOnClient(client -> client.gui.screen() == null ? "없음" : client.gui.screen().getClass().getSimpleName());
	}

	private void search(final String text) {
		this.context.runOnClient(client -> client.gui.screen().children().stream().filter(EditBox.class::isInstance).map(EditBox.class::cast).findFirst().orElseThrow().setValue(text));
		this.context.waitTicks(2);
	}

	/** 펼쳐진 나라 목록을 끝까지 내리며 찍고 맨 위로 되돌린다. */
	private void scrollCountries(final String name) {
		// 커서가 목록 위에 있어야 휠이 먹는다
		double[] list = this.context.computeOnClient(client -> client.gui.screen().children().stream().filter(child -> child.getClass().getSimpleName().equals("CountryList")).findFirst()
			.map(child -> new double[] {(child.getRectangle().left() + 60) * client.getWindow().getGuiScale(), (child.getRectangle().top() + 70) * client.getWindow().getGuiScale()}).orElseThrow());
		this.context.getInput().setCursorPos(list[0], list[1]);
		for (int page = 1; page <= 3; page++) {
			this.context.takeScreenshot(name + "-" + page);
			this.context.getInput().scroll(-8);
			this.context.waitTicks(2);
		}
		this.context.getInput().scroll(100);
		this.context.waitTicks(2);
	}

	private void press(final String label) {
		int[] at = this.context.computeOnClient(client -> client.gui.screen().children().stream().filter(Button.class::isInstance).map(Button.class::cast)
			.filter(button -> button.getMessage().getString().equals(label)).findFirst().map(button -> new int[] {button.getX() + 8, button.getY() + 6})
			.orElseThrow(() -> new AssertionError("단추가 없다: " + label)));
		this.clickAt(at[0], at[1]);
	}

	private void clickBook(final int x, final int y) {
		int[] corner = this.context.computeOnClient(client -> new int[] {(client.gui.screen().width - BOOK_WIDTH) / 2, (client.gui.screen().height - BOOK_HEIGHT) / 2});
		this.clickAt(corner[0] + x, corner[1] + y);
	}

	/** 도구 화면 옆 목록의 {@code row}번째 요리. */
	private void clickList(final int row) {
		int[] at = this.context.computeOnClient(client -> client.gui.screen().children().stream()
			.filter(child -> child.getClass().getSimpleName().equals("DishList")).findFirst()
			.map(child -> new int[] {child.getRectangle().left() + 40, child.getRectangle().top() + 8 + row * 18}).orElseThrow());
		this.clickAt(at[0], at[1]);
	}

	private void clickAt(final int x, final int y) {
		double scale = this.context.computeOnClient(client -> (double)client.getWindow().getGuiScale());
		this.context.getInput().setCursorPos(x * scale, y * scale);
		this.context.waitTicks(2);
		this.context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		this.context.waitTicks(6);
	}

	private void hoverSlot(final Predicate<ItemStack> wanted) {
		int[] at = this.context.computeOnClient(client -> {
			Screen screen = client.gui.screen();
			return client.player.inventoryMenu.slots.stream().filter(slot -> wanted.test(slot.getItem())).findFirst()
				.map(slot -> new int[] {(screen.width - 176) / 2 + slot.x + 8, (screen.height - 166) / 2 + slot.y + 8}).orElseThrow();
		});
		double scale = this.context.computeOnClient(client -> (double)client.getWindow().getGuiScale());
		this.context.getInput().setCursorPos(at[0] * scale, at[1] * scale);
		this.context.waitTicks(3);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
	}
}
