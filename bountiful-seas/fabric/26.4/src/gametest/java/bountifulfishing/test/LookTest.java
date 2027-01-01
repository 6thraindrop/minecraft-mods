package bountifulfishing.test;

import bountifulfishing.Bait;
import bountifulfishing.BountifulFishing;
import bountifulfishing.GatheringBlock;
import bountifulfishing.NetContent;
import bountifulfishing.Seaweed;
import bountifulfishing.SeaweedBlock;
import bountifulfishing.SeaweedCropBlock;
import bountifulfishing.SeaweedFarm;
import bountifulfishing.SeaweedFarmBlock;
import bountifulfishing.TrapBlockEntity;
import bountifulfishing.TrapContent;
import bountifulfishing.TrapMenu;
import bountifulfishing.client.TrapScreen;
import java.lang.reflect.Field;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** 게임 화면에서 그림, 설명, 통발, 낚싯대의 모습을 찍는다. */
public class LookTest implements FabricClientGameTest {
	private static final int FLOOR = -50;
	/** 마지막 장에서 다시마를 놓을 빈칸. */
	private static final int KELP = 27;

	private static BlockPos at(final int x, final int y, final int z) {
		return new BlockPos(x, FLOOR + y, z);
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
	}

	@Override
	public void runTest(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			client.getLanguageManager().setSelected("ko_kr");
			client.options.languageCode = "ko_kr";
			client.reloadResourcePacks();
		});
		context.waitTicks(5);
		context.waitFor(client -> client.gui.overlay() == null);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			var server = world.getServer();
			server.runCommand("gamerule minecraft:send_command_feedback false");
			server.runCommand("time set noon");
			server.runOnServer(s -> build(s.overworld()));
			server.runCommand("gamemode survival @a");
			server.runCommand("tp @a 4.5 %s 12.5 180 30".formatted(FLOOR + 1));
			context.waitTicks(10);
			this.items(context, world);
			// 물속에 들어가서 본다. 야간 투시가 있어야 물이 어둡지 않다
			server.runCommand("effect give @a minecraft:night_vision infinite 0 true");
			this.look(context, world, "seaweed", 13, 2.6, 17.2, 180, 22);
			this.look(context, world, "seaweed_left", 11.5, 2.2, 16, 180, 22);
			this.look(context, world, "seaweed_right", 14.5, 2.2, 16, 180, 22);
			this.look(context, world, "farm_below", -1, 1.9, 17.4, 180, -8);
			server.runCommand("effect clear @a");
			this.look(context, world, "farm_above", -1, 6.2, 18.5, 180, 40);
			this.look(context, world, "nets_above", -1, 5.4, 1.6, 180, 35);
			this.look(context, world, "straw_close", -1, 5.6, 0.2, 180, 50);
			this.castNet(context, world);
			server.runCommand("effect give @a minecraft:night_vision infinite 0 true");
			this.look(context, world, "nets_below", -1, 1.9, 1, 180, -5);
			server.runCommand("effect clear @a");
			this.trap(context, world);
			this.rods(context, world);
		}
	}

	private static void build(final ServerLevel level) {
		for (BlockPos pos : BlockPos.betweenClosed(at(-6, 0, -6), at(16, 9, 18))) {
			level.setBlock(pos, (pos.getY() == FLOOR ? Blocks.SMOOTH_STONE : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		seaweeds(level);
		farm(level);
		nets(level);
		// 마른 바닥의 통발과, 유리 수조 안에 잠긴 통발
		level.setBlockAndUpdate(at(2, 1, 8), TrapContent.BLOCK.defaultBlockState());
		for (BlockPos pos : BlockPos.betweenClosed(at(4, 1, 2), at(10, 3, 8))) {
			boolean wall = pos.getX() == 4 || pos.getX() == 10 || pos.getZ() == 2 || pos.getZ() == 8;
			level.setBlock(pos, (wall ? Blocks.GLASS : Blocks.WATER).defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		level.setBlockAndUpdate(at(7, 1, 7), TrapContent.BLOCK.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true));
		TrapBlockEntity trap = (TrapBlockEntity)level.getBlockEntity(at(7, 1, 7));
		trap.setItem(TrapBlockEntity.BAIT, new ItemStack(Bait.CUT.item, 12));
		trap.setItem(1, new ItemStack(item("crayfish"), 3));
		trap.setItem(2, new ItemStack(item("freshwater_prawn"), 8));
	}

	/** 유리 수조에 해초를 종류마다 한 줄씩, 어린 것을 앞에 심는다. */
	private static void seaweeds(final ServerLevel level) {
		for (BlockPos pos : BlockPos.betweenClosed(at(9, 1, 11), at(16, 3, 18))) {
			boolean wall = pos.getX() == 9 || pos.getX() == 16 || pos.getZ() == 11 || pos.getZ() == 18;
			level.setBlock(pos, (wall ? Blocks.GLASS : Blocks.WATER).defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		for (int i = 0; i < Seaweed.ALL.size(); i++) {
			for (int age = 0; age <= SeaweedBlock.GROWN; age++) {
				level.setBlock(at(10 + i, 1, 14 - age), Seaweed.ALL.get(i).block().defaultBlockState().setValue(SeaweedBlock.AGE, age), Block.UPDATE_CLIENTS);
			}
		}
	}

	/** 수조의 수면에 밧줄 세 줄과 발 세 줄을 띄운다. 앞에서부터 빈 것, 어린 것, 자란 것이다. */
	private static void farm(final ServerLevel level) {
		for (BlockPos pos : BlockPos.betweenClosed(at(-5, 1, 11), at(3, 3, 18))) {
			boolean wall = pos.getX() == -5 || pos.getX() == 3 || pos.getZ() == 11 || pos.getZ() == 18;
			level.setBlock(pos, (wall ? Blocks.GLASS : Blocks.WATER).defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		int x = -4;
		for (SeaweedFarm farm : SeaweedFarm.values()) {
			for (Block crop : farm.crops().values()) {
				level.setBlock(at(x, 3, 15), farm.block.defaultBlockState().setValue(SeaweedFarmBlock.AXIS, Direction.Axis.Z), Block.UPDATE_CLIENTS);
				for (int age = 0; age <= SeaweedCropBlock.GROWN; age++) {
					level.setBlock(at(x, 3, 14 - age), crop.defaultBlockState().setValue(SeaweedFarmBlock.AXIS, Direction.Axis.Z).setValue(SeaweedCropBlock.AGE, age), Block.UPDATE_CLIENTS);
				}
				x++;
			}
		}
	}

	/** 수조에 그물을 두 줄 높이로 치고 짚단을 띄운다. 왼쪽부터 빈 것에서 가득 찬 것이다. */
	private static void nets(final ServerLevel level) {
		for (BlockPos pos : BlockPos.betweenClosed(at(-5, 1, -6), at(3, 3, 2))) {
			boolean wall = pos.getX() == -5 || pos.getX() == 3 || pos.getZ() == -6 || pos.getZ() == 2;
			level.setBlock(pos, (wall ? Blocks.GLASS : Blocks.WATER).defaultBlockState(), Block.UPDATE_CLIENTS);
		}
		for (int fill = 0; fill <= GatheringBlock.FULL; fill++) {
			BlockState net = Block.byItem(NetContent.FISHING_NET).defaultBlockState().setValue(GatheringBlock.FILL, fill);
			level.setBlockAndUpdate(at(-3 + fill, 2, -4), net);
			level.setBlockAndUpdate(at(-3 + fill, 3, -4), net);
			level.setBlockAndUpdate(at(-3 + fill, 3, -2), Block.byItem(NetContent.SPAWNING_STRAW).defaultBlockState().setValue(GatheringBlock.FILL, fill));
		}
	}

	private static Item item(final String name) {
		return BuiltInRegistries.ITEM.getValue(BountifulFishing.id(name));
	}

	private void items(final ClientGameTestContext context, final TestSingleplayerContext world) {
		List<Item> all = BuiltInRegistries.ITEM.stream().filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(BountifulFishing.ID)).toList();
		check(all.size() == 183, "아이템의 수가 " + all.size());
		for (int page = 0; page * 36 < all.size(); page++) {
			int from = page * 36;
			world.getServer().runOnServer(server -> {
				var inventory = server.getPlayerList().getPlayers().getFirst().getInventory();
				inventory.clearContent();
				for (int i = from; i < Math.min(from + 36, all.size()); i++) {
					inventory.setItem(i - from, new ItemStack(all.get(i)));
				}
				if (from + 36 >= all.size()) {
					inventory.setItem(KELP, new ItemStack(Items.KELP));
					inventory.setItem(KELP + 1, new ItemStack(Items.DRIED_KELP));
				}
			});
			context.waitTicks(5);
			context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
			context.getInput().setCursorPos(2, 2);
			context.waitTicks(3);
			context.takeScreenshot("items_" + page);
			for (String name : new String[] {"trout", "oyster", "iron_fishing_rod", "cooked_trout", "wakame"}) {
				int index = all.indexOf(item(name)) - from;
				if (index >= 0 && index < 36) {
					this.hover(context, index);
					context.takeScreenshot("tooltip_" + name);
				}
			}
			if (from + 36 >= all.size()) {
				this.hover(context, KELP);
				context.takeScreenshot("tooltip_kelp");
				this.hover(context, KELP + 1);
				context.takeScreenshot("tooltip_dried_kelp");
			}
			context.setScreen(() -> null);
		}
		context.runOnClient(client -> {
			// 계절 모드가 함께 있으면 해초에만 제철이 한 줄 더 나온다
			boolean seasons = FabricLoader.getInstance().isModLoaded("farming_season");
			List<String> kelp = new ItemStack(Items.KELP).getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL).stream().map(Component::getString).toList();
			check(kelp.equals(seasons ? List.of("다시마", "제철: 봄, 겨울") : List.of("다시마")), "다시마의 설명: " + kelp);
			for (Item item : all) {
				String name = new ItemStack(item).getHoverName().getString();
				List<Component> lines = new ItemStack(item).getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL);
				check(lines.size() == (seasons && Seaweed.ALL.stream().anyMatch(seaweed -> seaweed.item() == item) ? 2 : 1), name + "의 설명: " + lines);
				check(!name.contains("."), "이름이 없다: " + name);
			}
			check(new ItemStack(Items.KELP).getHoverName().getString().equals("다시마") && new ItemStack(Items.DRIED_KELP).getHoverName().getString().equals("말린 다시마"), "켈프의 이름이 다시마여야 한다");
			CreativeModeTabs.tryRebuildTabContents(client.level.enabledFeatures(), false, client.level.registryAccess());
			CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(BountifulFishing.id("fishing"));
			// 우리 아이템 183개에 바닐라 물고기 4종과 켈프, 말린 켈프가 더 있다
			check(tab.getDisplayName().getString().equals("Bountiful Seas") && tab.getDisplayItems().size() == 189, tab.getDisplayName().getString() + " 탭의 아이템이 " + tab.getDisplayItems().size() + "개다");
		});
	}

	/** 소지품의 {@code index}번 칸에 마우스를 올린다. */
	private void hover(final ClientGameTestContext context, final int index) {
		double[] place = context.computeOnClient(client -> {
			AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>)client.gui.screen();
			Slot slot = screen.getMenu().slots.stream().filter(s -> s.container == client.player.getInventory() && s.getContainerSlot() == index).findFirst().orElseThrow();
			double scale = client.getWindow().getGuiScale();
			return new double[] {(corner(screen, "leftPos") + slot.x + 8) * scale, (corner(screen, "topPos") + slot.y + 8) * scale};
		});
		context.getInput().setCursorPos(place[0], place[1]);
		context.waitTicks(3);
	}

	private static int corner(final Screen screen, final String name) {
		try {
			Field field = AbstractContainerScreen.class.getDeclaredField(name);
			field.setAccessible(true);
			return field.getInt(screen);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private void look(final ClientGameTestContext context, final TestSingleplayerContext world, final String name, final double x, final double y, final double z, final int yaw, final int pitch) {
		world.getServer().runCommand("gamemode spectator @a");
		world.getServer().runCommand("tp @a %s %s %s %s %s".formatted(x, FLOOR + y - 1.62, z, yaw, pitch));
		context.waitTicks(10);
		world.getConnection().waitForChunksRender();
		context.waitTicks(5);
		context.takeScreenshot(name);
	}

	/** 투망을 던져 날아가는 모습을 찍는다. */
	private void castNet(final ClientGameTestContext context, final TestSingleplayerContext world) {
		var server = world.getServer();
		server.runCommand("clear @a");
		server.runCommand("gamemode survival @a");
		server.runCommand("item replace entity @a weapon.mainhand with bountiful_seas:casting_net");
		server.runOnServer(s -> s.overworld().setBlockAndUpdate(at(-1, 3, 3), Blocks.OAK_PLANKS.defaultBlockState()));
		server.runCommand("tp @a -0.5 %s 3.5 180 -5".formatted(FLOOR + 4));
		context.waitTicks(20);
		context.takeScreenshot("casting_net_held");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(4);
		context.takeScreenshot("casting_net_thrown");
		context.waitTicks(30);
	}

	private void trap(final ClientGameTestContext context, final TestSingleplayerContext world) {
		var server = world.getServer();
		server.runCommand("clear @a");
		this.look(context, world, "trap_close", 3.6, 2.9, 10.2, 145, 38);
		this.look(context, world, "trap_in_water", 7.5, 2.6, 11.0, 180, 20);
		// 사람이 하듯 물속에 들어가 통발을 우클릭해 연다
		server.runCommand("gamemode survival @a");
		server.runCommand("tp @a 7.5 %s 5.5 0 45".formatted(FLOOR + 1));
		context.waitTicks(10);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(25);
		context.runOnClient(client -> {
			check(client.player.containerMenu instanceof TrapMenu && client.gui.screen() instanceof TrapScreen, "통발 화면이 열려야 하는데 " + client.gui.screen());
		});
		context.getInput().setCursorPos(2, 2);
		context.waitTicks(2);
		context.takeScreenshot("trap_screen");
		server.runOnServer(s -> s.getPlayerList().getPlayers().getFirst().closeContainer());
		context.waitTicks(3);
	}

	private void rods(final ClientGameTestContext context, final TestSingleplayerContext world) {
		var server = world.getServer();
		server.runCommand("gamemode survival @a");
		server.runCommand("tp @a 7.5 %s 11.5 180 5".formatted(FLOOR + 3));
		server.runOnServer(s -> s.overworld().setBlockAndUpdate(at(7, 2, 11), Blocks.OAK_PLANKS.defaultBlockState()));
		for (String name : new String[] {"iron_fishing_rod", "diamond_fishing_rod"}) {
			server.runCommand("item replace entity @a weapon.mainhand with bountiful_seas:" + name);
			server.runCommand("item replace entity @a weapon.offhand with bountiful_seas:earthworm 5");
			context.waitTicks(15);
			context.takeScreenshot(name + "_held");
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(25);
			context.runOnClient(client -> check(client.player.fishing != null, name + "의 찌가 없다"));
			context.takeScreenshot(name + "_cast");
			context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(3);
			context.takeScreenshot(name + "_third_person");
			context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			context.getInput().pressKey(options -> options.keyUse);
			context.waitTicks(10);
		}
	}
}
