package bountifulcrops.test;

import bountifulcrops.core.FruitLeavesBlock;
import bountifulcrops.seasons.WinterCover;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** 새로 만든 보통 월드에서 기후마다 한 곳을 골라, 저절로 난 야생 작물과 과일나무를 세고 찍는다. */
final class WildScreens {
	private static final int RADIUS = 6;
	private static final int SHOTS = 3;
	private static final Map<String, ResourceKey<Biome>> PLACES = new LinkedHashMap<>();

	static {
		PLACES.put("forest", Biomes.FOREST);
		PLACES.put("taiga", Biomes.TAIGA);
		PLACES.put("jungle", Biomes.JUNGLE);
		PLACES.put("desert", Biomes.DESERT);
		PLACES.put("swamp", Biomes.SWAMP);
	}

	private record Patch(String id, List<BlockPos> blocks) {
	}

	private record View(Vec3 eye, float yaw, float pitch) {
	}

	private final ClientGameTestContext context;
	private final TestSingleplayerContext world;
	private final TestServerContext server;

	WildScreens(final ClientGameTestContext context, final TestSingleplayerContext world) {
		this.context = context;
		this.world = world;
		this.server = world.getServer();
	}

	void run() {
		boolean snowed = false;
		for (Map.Entry<String, ResourceKey<Biome>> place : PLACES.entrySet()) {
			String name = place.getKey();
			BlockPos center = this.server.computeOnServer(server -> {
				var found = server.overworld().findClosestBiome3d(biome -> biome.is(place.getValue()), new BlockPos(0, 80, 0), 6400, 32, 64);
				return found == null ? null : found.getFirst();
			});
			if (center == null) {
				System.out.println("NATURE " + name + " not found");
				continue;
			}
			int cx = center.getX() >> 4;
			int cz = center.getZ() >> 4;
			this.force(cx, cz, true);
			this.server.waitFor(server -> loaded(server.overworld(), cx, cz), 2400);
			List<Patch> patches = this.server.computeOnServer(server -> patches(server.overworld(), cx, cz, place.getValue()));
			Map<String, Integer> counts = new TreeMap<>();
			patches.forEach(patch -> counts.merge(patch.id, 1, Integer::sum));
			System.out.println("NATURE " + name + " at " + center.toShortString() + ", " + patches.size() + " patches in " + (2 * RADIUS + 1) * (2 * RADIUS + 1) + " chunks: " + counts);
			int shot = 0;
			List<String> shown = new ArrayList<>();
			for (Patch patch : patches) {
				if (shot == SHOTS || shown.contains(patch.id)) {
					continue;
				}
				View view = this.server.computeOnServer(server -> view(server.overworld(), patch));
				if (view != null) {
					shown.add(patch.id);
					System.out.println("SCREEN 9-" + name + "-" + shot + " " + patch.id + " x" + patch.blocks.size() + " at " + patch.blocks.getFirst().toShortString());
					this.shoot("9-" + name + "-" + shot++, view);
					// 겨울에 눈이 오는 바이옴에서 한 번만 겨울을 보낸다
					if (!snowed && this.server.computeOnServer(server -> server.overworld().getBiome(patch.blocks.getFirst()).is(WinterCover.SNOWS_IN_WINTER))) {
						snowed = true;
						this.winter(view);
					}
				}
			}
			this.force(cx, cz, false);
		}
	}

	/** 같은 자리에 눈이 쌓이는 모습. 찍은 뒤에는 다시 봄이 되어 녹는다. */
	private void winter(final View view) {
		this.server.runCommand("time add 720000");
		this.server.runCommand("weather rain");
		this.server.runCommand("gamerule minecraft:random_tick_speed 100");
		this.context.waitTicks(200);
		this.shoot("9-snow-winter", view);
		this.server.runCommand("time add 240000");
		this.server.runCommand("weather clear");
		this.context.waitTicks(200);
		this.server.runCommand("gamerule minecraft:random_tick_speed 0");
		this.shoot("9-snow-spring", view);
	}

	private void shoot(final String name, final View view) {
		this.server.runCommand("tp @a " + view.eye.x + " " + (view.eye.y - 1.62) + " " + view.eye.z + " " + view.yaw + " " + view.pitch);
		this.context.waitTicks(10);
		this.world.getConnection().waitForChunksRender(false);
		this.context.waitTicks(10);
		this.context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1280, 720).disableCounterPrefix());
	}

	private void force(final int cx, final int cz, final boolean on) {
		this.server.runOnServer(server -> {
			for (int x = -RADIUS; x <= RADIUS; x++) {
				for (int z = -RADIUS; z <= RADIUS; z++) {
					server.overworld().setChunkForced(cx + x, cz + z, on);
				}
			}
		});
	}

	private static boolean loaded(final ServerLevel level, final int cx, final int cz) {
		for (int x = -RADIUS; x <= RADIUS; x++) {
			for (int z = -RADIUS; z <= RADIUS; z++) {
				if (level.getChunkSource().getChunkNow(cx + x, cz + z) == null) {
					return false;
				}
			}
		}
		return true;
	}

	private static String wildId(final BlockState state) {
		Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		return id.getNamespace().startsWith("bountiful_") && (id.getPath().startsWith("wild_") || state.getBlock() instanceof FruitLeavesBlock) ? id.getPath() : null;
	}

	/** 같은 작물이 가까이 모여 있으면 한 무리로 센다. 큰 무리가 앞에 온다. */
	private static List<Patch> patches(final ServerLevel level, final int cx, final int cz, final ResourceKey<Biome> wanted) {
		List<Patch> patches = new ArrayList<>();
		for (int x = -RADIUS; x <= RADIUS; x++) {
			for (int z = -RADIUS; z <= RADIUS; z++) {
				LevelChunk chunk = level.getChunk(cx + x, cz + z);
				for (int i = 0; i < chunk.getSectionsCount(); i++) {
					LevelChunkSection section = chunk.getSection(i);
					if (!section.maybeHas(state -> wildId(state) != null)) {
						continue;
					}
					int bottom = chunk.getSectionYFromSectionIndex(i) << 4;
					for (BlockPos in : BlockPos.betweenClosed(0, 0, 0, 15, 15, 15)) {
						String id = wildId(section.getBlockState(in.getX(), in.getY(), in.getZ()));
						if (id != null) {
							BlockPos pos = chunk.getPos().getBlockAt(in.getX(), bottom + in.getY(), in.getZ());
							patches.stream().filter(patch -> patch.id.equals(id) && patch.blocks.getFirst().closerThan(pos, 14)).findFirst().orElseGet(() -> {
								Patch patch = new Patch(id, new ArrayList<>());
								patches.add(patch);
								return patch;
							}).blocks.add(pos);
						}
					}
				}
			}
		}
		// 옆 바이옴의 것보다 찾던 바이옴의 것을, 잎이 많은 나무보다 야생 작물을 먼저 둔다
		patches.sort(Comparator.comparing((Patch patch) -> !level.getBiome(patch.blocks.getFirst()).is(wanted)).thenComparing(patch -> patch.id.endsWith("_leaves")).thenComparing(patch -> -patch.blocks.size()));
		return patches;
	}

	/** 무리가 가려지지 않고 보이는 자리를 둘레에서 찾는다. */
	private static View view(final ServerLevel level, final Patch patch) {
		Vec3 middle = Vec3.ZERO;
		for (BlockPos pos : patch.blocks) {
			middle = middle.add(Vec3.atCenterOf(pos).scale(1.0 / patch.blocks.size()));
		}
		View best = null;
		int most = 0;
		for (int[] away : new int[][] {{7, 4}, {9, 6}, {5, 6}}) {
			for (int yaw = 0; yaw < 360; yaw += 30) {
				double turn = Math.toRadians(yaw);
				Vec3 eye = middle.add(Math.sin(turn) * away[0], away[1], -Math.cos(turn) * away[0]);
				if (!level.getBlockState(BlockPos.containing(eye)).isAir()) {
					continue;
				}
				int seen = 0;
				for (BlockPos pos : patch.blocks) {
					BlockHitResult hit = level.clip(new ClipContext(eye, Vec3.atCenterOf(pos), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, CollisionContext.empty()));
					if (hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(pos)) {
						seen++;
					}
				}
				if (seen > most) {
					most = seen;
					best = new View(eye, yaw, (float) Math.toDegrees(Math.atan2(away[1], away[0])));
				}
			}
		}
		return best;
	}
}
