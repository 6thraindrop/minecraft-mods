package bountifulcrops.cooking;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.slf4j.LoggerFactory;

/** 요리사의 직업과 거래, 마을 식당을 확인한다. */
public class CookTest {
	private static final List<String> VILLAGES = List.of("plains", "desert", "savanna", "snowy", "taiga");
	private static final int VILLAGES_TO_TRY = 100;

	/** 주민은 밤에 일터를 찾아가지 않는다. 시험 월드는 이어 쓰여 밤일 수 있으므로 낮으로 바꾼다. */
	@GameTest(maxTicks = 600, environment = "bountiful_tests:day")
	public void ovenTurnsUnemployedVillagerIntoCook(final GameTestHelper test) {
		// 시험 환경이 맞춘 시각은 땅을 불러오는 동안 밤까지 지나갈 수 있어서, 시작할 때 다시 맞춘다
		test.setTime(6000);
		for (int x = 0; x < 8; x++) {
			for (int z = 0; z < 8; z++) {
				test.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
			}
		}
		test.setBlock(new BlockPos(5, 2, 3), BountifulCooking.TOOLS.get(Tool.OVEN));
		Villager villager = test.spawn(EntityTypes.VILLAGER, new BlockPos(2, 2, 3));
		expect(test, villager.getVillagerData().profession().is(VillagerProfession.NONE), "처음에는 직업이 없어야 한다");
		test.succeedWhen(() -> expect(test, villager.getVillagerData().profession().is(Cook.PROFESSION), "오븐이 가까이 있으면 요리사가 되어야 한다"));
	}

	@GameTest
	public void cookBuysDishesOfItsLevelAndSellsMaterials(final GameTestHelper test) {
		List<Grade> grades = List.of(Grade.SIMPLE, Grade.COMMON, Grade.COMMON, Grade.FINE, Grade.PREMIUM);
		for (int level = 1; level <= 5; level++) {
			Villager cook = test.spawn(EntityTypes.VILLAGER, new BlockPos(2, 2, 2));
			cook.setVillagerData(cook.getVillagerData().withProfession(test.getLevel().registryAccess(), Cook.PROFESSION).withLevel(level));
			MerchantOffers offers = cook.getOffers();
			expect(test, offers.size() == 9, level + "레벨에 요리 8개와 재료 1개의 거래를 얻어야 한다: " + offers.size());
			for (MerchantOffer offer : offers.subList(0, 8)) {
				Food food = food(offer.getCostA().getItem());
				expect(test, food.grade().orElseThrow() == grades.get(level - 1), level + "레벨이 다른 등급의 " + food.id() + "을(를) 산다");
				expectPrice(test, offer);
				expect(test, offer.take(offer.getCostA().copy(), ItemStack.EMPTY), food.id() + "을(를) 팔 수 없다");
			}
			expectPrice(test, offers.get(8));
			cook.discard();
		}
		test.succeed();
	}

	/** 동전 주민 거래 모드와 함께 켜면 에메랄드 1개가 은화 1개가 된다. */
	private static boolean isMoney(final ItemStack stack) {
		return FabricLoader.getInstance().isModLoaded("currency_reform")
			? BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().equals("currency_reform:silver_coin")
			: stack.is(Items.EMERALD);
	}

	/** 규칙 문서의 값 표와 견준다. */
	private static void expectPrice(final GameTestHelper test, final MerchantOffer offer) {
		if (isMoney(offer.getCostA())) {
			expect(test, !food(offer.getResult().getItem()).isDish(), "중간 재료만 팔아야 한다: " + offer.getResult());
			expect(test, offer.getCostA().getCount() == 1 && offer.getResult().getCount() == 4 && offer.getMaxUses() == 12, "재료의 값이 다르다: " + offer.getResult());
			return;
		}
		Grade grade = food(offer.getCostA().getItem()).grade().orElseThrow();
		int[] price = switch (grade) {
			case SIMPLE -> new int[] {8, 1, 12};
			case COMMON -> new int[] {4, 1, 12};
			case FINE -> new int[] {2, 1, 12};
			case PREMIUM -> new int[] {1, 2, 6};
		};
		expect(test, isMoney(offer.getResult()) && offer.getCostA().getCount() == price[0] && offer.getResult().getCount() == price[1] && offer.getMaxUses() == price[2],
			offer.getCostA() + "의 값이 다르다: " + offer.getResult() + ", " + offer.getMaxUses() + "번");
	}

	@GameTest
	public void grownCookNeverRepeatsTrades(final GameTestHelper test) {
		RandomSource random = RandomSource.create(1L);
		Set<Item> bought = new HashSet<>();
		Set<Item> sold = new HashSet<>();
		for (int i = 0; i < 2000; i++) {
			MerchantOffers offers = new MerchantOffers();
			for (int level = 1; level <= 5; level++) {
				Cook.addOffers(offers, level, random);
			}
			Set<Item> dishes = new HashSet<>();
			Set<Item> materials = new HashSet<>();
			for (MerchantOffer offer : offers) {
				(isMoney(offer.getCostA()) ? materials : dishes).add(isMoney(offer.getCostA()) ? offer.getResult().getItem() : offer.getCostA().getItem());
			}
			expect(test, dishes.size() == 40 && materials.size() == 5 && offers.size() == 45, "다 키우면 서로 다른 요리 40가지와 재료 5가지여야 한다: " + dishes.size() + ", " + materials.size());
			bought.addAll(dishes);
			sold.addAll(materials);
		}
		BountifulCooking.FOODS.forEach((food, item) -> expect(test, (food.isDish() ? bought : sold).contains(item) == food.isAvailable(),
			food.id() + (food.isAvailable() ? "이(가) 거래에 나오지 않는다" : "은(는) 만들 수 없는데 거래에 나온다")));
		test.succeed();
	}

	/** 구조물 파일에 잘못 적은 블록은 조용히 공기나 기본 상태가 되므로 이름과 상태를 하나하나 본다. */
	@GameTest
	public void restaurantsUseRealBlocks(final GameTestHelper test) throws IOException {
		for (String village : VILLAGES) {
			CompoundTag file;
			try (var stream = CookTest.class.getResourceAsStream("/data/" + BountifulCooking.ID + "/structure/village/" + village + "/restaurant.nbt")) {
				file = NbtIo.readCompressed(stream, NbtAccounter.unlimitedHeap());
			}
			for (Tag tag : file.getListOrEmpty("palette")) {
				CompoundTag state = (CompoundTag)tag;
				String id = state.getStringOr("id", "");
				Block block = BuiltInRegistries.BLOCK.getOptional(Identifier.parse(id)).orElse(null);
				expect(test, block != null, village + " 식당에 없는 블록 " + id);
				CompoundTag properties = state.getCompoundOrEmpty("properties");
				for (String name : properties.keySet()) {
					Property<?> property = block.getStateDefinition().getProperty(name);
					expect(test, property != null && property.getValue(properties.getStringOr(name, "")).isPresent(), village + " 식당의 " + id + "에 없는 상태 " + name);
				}
			}
		}
		test.succeed();
	}

	@GameTest
	public void villagesSometimesHaveRestaurants(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		StringBuilder report = new StringBuilder();
		for (String village : VILLAGES) {
			Holder<Structure> structure = village(level, village);
			int with = 0;
			for (int i = 0; i < VILLAGES_TO_TRY; i++) {
				List<PoolElementStructurePiece> found = restaurants(generate(level, structure, i)).toList();
				expect(test, found.stream().allMatch(piece -> piece.getElement().toString().contains("/" + village + "/")), village + " 마을에 다른 마을의 식당이 생겼다");
				with += found.isEmpty() ? 0 : 1;
			}
			report.append(' ').append(village).append(' ').append(with).append('/').append(VILLAGES_TO_TRY);
			expect(test, with > VILLAGES_TO_TRY / 10 && with < VILLAGES_TO_TRY * 6 / 10, village + " 마을의 식당은 가끔 생겨야 한다: " + with + "/" + VILLAGES_TO_TRY);
		}
		LoggerFactory.getLogger("CookTest").info("식당이 생긴 마을:{}", report);
		test.succeed();
	}

	/** 블록은 놓지 않고 어떤 건물이 어디에 설지만 정한다. */
	private static StructureStart generate(final ServerLevel level, final Holder<Structure> structure, final int number) {
		var chunks = level.getChunkSource();
		return structure.value().generate(
			structure, level.dimension(), level.registryAccess(), chunks.getGenerator(), chunks.getGenerator().getBiomeSource(), chunks.randomState().createClimateSampler(SamplerContext.EMPTY_UNCACHED),
			chunks.randomState(), level.getStructureTemplateManager(), number, new ChunkPos(number * 20, 0), level, biome -> true
		);
	}

	/** 식당이 있는 마을을 하나씩 실제로 놓아 본다. 버려진 마을은 게임이 문과 횃불을 없애므로 뺀다. */
	@GameTest
	public void placedRestaurantIsReadyForCook(final GameTestHelper test) {
		ServerLevel level = test.getLevel();
		for (String village : VILLAGES) {
			Holder<Structure> structure = village(level, village);
			StructureStart start = IntStream.range(0, VILLAGES_TO_TRY).mapToObj(i -> generate(level, structure, i))
				.filter(made -> restaurants(made).findAny().isPresent() && made.getPieces().stream().noneMatch(piece -> piece instanceof PoolElementStructurePiece part && part.getElement().toString().contains("/zombie/")))
				.findFirst().orElseThrow();
			BoundingBox box = restaurants(start).findFirst().orElseThrow().getBoundingBox();
			ChunkPos.rangeClosed(ChunkPos.containing(new BlockPos(box.minX(), 0, box.minZ())), ChunkPos.containing(new BlockPos(box.maxX(), 0, box.maxZ()))).forEach(chunk -> {
				level.getChunk(chunk.x(), chunk.z());
				start.placeInChunk(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(),
					new BoundingBox(chunk.getMinBlockX(), level.getMinY(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxY(), chunk.getMaxBlockZ()), chunk);
			});
			List<BlockPos> blocks = BlockPos.betweenClosedStream(box).map(BlockPos::immutable).toList();
			List<BlockPos> ovens = blocks.stream().filter(pos -> level.getBlockEntity(pos) instanceof MachineBlockEntity machine && machine.getBlockState().is(BountifulCooking.TOOLS.get(Tool.OVEN))).toList();
			expect(test, ovens.size() == 1, village + " 식당에 오븐이 하나 있어야 한다: " + ovens.size());
			expect(test, level.getPoiManager().getType(ovens.getFirst()).filter(type -> type.is(Cook.POI)).isPresent(), village + " 식당의 오븐이 요리사의 일터가 아니다");
			expect(test, blocks.stream().noneMatch(pos -> level.getBlockState(pos).is(Blocks.JIGSAW)), village + " 식당에 구조물용 블록이 남았다");
			BlockPos door = blocks.stream().filter(pos -> level.getBlockState(pos).getBlock() instanceof DoorBlock).findFirst().orElseThrow();
			BlockPos step = door.below().relative(level.getBlockState(door).getValue(DoorBlock.FACING).getOpposite());
			expect(test, level.getBlockState(step).getBlock() instanceof StairBlock, village + " 식당의 문 앞에 계단이 없다: " + level.getBlockState(step));
			BlockPos front = ovens.getFirst().relative(level.getBlockState(ovens.getFirst()).getValue(KitchenBlock.FACING));
			expect(test, level.getBlockState(front).isAir() && level.getBlockState(front.above()).isAir(), village + " 식당의 오븐 앞에 설 자리가 없다");
		}
		test.succeed();
	}

	@GameTest
	public void abandonedVillagesHaveRestaurantsToo(final GameTestHelper test) {
		var pools = test.getLevel().registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL);
		for (String village : VILLAGES) {
			expect(test, pools.getValue(Identifier.withDefaultNamespace("village/" + village + "/zombie/houses")).getShuffledTemplates(test.getLevel().getRandom()).stream()
				.anyMatch(house -> house.toString().contains(BountifulCooking.ID + ":village/" + village + "/restaurant")), "버려진 " + village + " 마을에 식당이 없다");
		}
		test.succeed();
	}

	private static Holder<Structure> village(final ServerLevel level, final String village) {
		return level.registryAccess().getOrThrow(ResourceKey.create(Registries.STRUCTURE, Identifier.withDefaultNamespace("village_" + village)));
	}

	private static Stream<PoolElementStructurePiece> restaurants(final StructureStart start) {
		return start.getPieces().stream().filter(PoolElementStructurePiece.class::isInstance).map(PoolElementStructurePiece.class::cast)
			.filter(piece -> piece.getElement().toString().contains(BountifulCooking.ID + ":village/"));
	}

	private static Food food(final Item item) {
		return BountifulCooking.FOODS.entrySet().stream().filter(entry -> entry.getValue() == item).findFirst().orElseThrow().getKey();
	}

	private static void expect(final GameTestHelper test, final boolean condition, final String message) {
		test.assertTrue(condition, Component.literal(message));
	}
}
