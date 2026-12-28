package coppercircuits.wire;

import coppercircuits.device.Linking;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChangeOverTimeBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.WoolCarpetBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/** 바닥, 벽, 천장에 붙는 구리 전선. 한 칸의 여섯 면에 하나씩 붙을 수 있다. */
public class CopperWireBlock extends BaseEntityBlock {
	/** 붙은 면들. 면의 순서번째 비트가 그 면이다. */
	private static final List<List<Direction>> FACE_LISTS = IntStream.range(0, 64)
		.mapToObj(mask -> Arrays.stream(Direction.values()).filter(face -> (mask & 1 << face.ordinal()) != 0).toList())
		.toList();
	private static final Map<Direction, BooleanProperty> FACES = new EnumMap<>(Map.of(
		Direction.DOWN, BooleanProperty.create("down"), Direction.UP, BooleanProperty.create("up"),
		Direction.NORTH, BooleanProperty.create("north"), Direction.SOUTH, BooleanProperty.create("south"),
		Direction.WEST, BooleanProperty.create("west"), Direction.EAST, BooleanProperty.create("east")
	));
	/** 양탄자 하나로 씌우는 전선 수. 조합할 때와 같다. */
	private static final int STRANDS_PER_CARPET = 8;
	private static final int RUST_DISTANCE = 4;
	/** 바닐라 구리와 같은 값. 하루에 한 번쯤 녹슬 기회가 온다. */
	private static final float RUST_CHANCE = 0.05688889F;
	/** 켜져 있으면 전선이 신호를 내지 않는다. 전선과 가루가 서로의 신호를 읽지 않게 할 때 쓴다. */
	private static boolean muted;

	public CopperWireBlock(final BlockBehaviour.Properties properties) {
		super(properties);
		BlockState state = this.stateDefinition.any();
		for (BooleanProperty face : FACES.values()) {
			state = state.setValue(face, false);
		}

		this.registerDefaultState(state);
	}

	/** @return 바꾸기 전의 값 */
	public static boolean setMuted(final boolean value) {
		boolean before = muted;
		muted = value;
		return before;
	}

	// ---- 붙은 면 ----

	public static boolean hasFace(final BlockState state, final Direction face) {
		return state.getBlock() instanceof CopperWireBlock && state.getValue(FACES.get(face));
	}

	static boolean hasAnyFace(final BlockState state) {
		return state.getBlock() instanceof CopperWireBlock;
	}

	static List<Direction> faces(final BlockState state) {
		int mask = 0;
		for (Direction face : Direction.values()) {
			mask |= hasFace(state, face) ? 1 << face.ordinal() : 0;
		}

		return FACE_LISTS.get(mask);
	}

	/** 그쪽 블록에 전선을 붙일 수 있는지. {@link MultifaceBlock#canAttachTo}와 답이 같고, 꽉 찬 블록이면 모양을 따지지 않아 빠르다. */
	static boolean canHold(final BlockGetter level, final BlockPos pos, final Direction face) {
		BlockPos support = pos.relative(face);
		return level.getBlockState(support).isCollisionShapeFullBlock(level, support) || MultifaceBlock.canAttachTo(level, pos, face);
	}

	BlockState withFace(final BlockState state, final Direction face, final boolean present) {
		return (state.is(this) ? state : this.defaultBlockState()).setValue(FACES.get(face), present);
	}

	@Override
	protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
		FACES.values().forEach(builder::add);
	}

	@Override
	public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state) {
		return new CopperWireBlockEntity(pos, state);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext context) {
		return level.getBlockEntity(pos) instanceof CopperWireBlockEntity wire ? wire.shape() : WireShapes.of(Direction.DOWN, 0);
	}

	/** 그 면의 전선을 감싸는 모양. 눈에 보이는 전선보다 조금 크다. */
	public static VoxelShape outline(final Strand strand, final Direction face) {
		return WireShapes.of(face, strand.arms);
	}

	/** 조준한 자리에 있는 전선의 면. 겹치는 곳에서는 벽에 더 가까운 쪽이다. */
	public static @Nullable Direction faceAt(final BlockGetter level, final BlockPos pos, final Vec3 hit) {
		Vec3 local = hit.subtract(Vec3.atLowerCornerOf(pos));
		return faces(level.getBlockState(pos)).stream()
			.filter(face -> {
				Strand strand = WireNetwork.strandAt(level, pos, face);
				return strand != null && WireShapes.touches(face, strand.arms, local);
			})
			.min(Comparator.comparingDouble(face -> WireShapes.depth(face, local)))
			.orElse(null);
	}

	@Override
	protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos) {
		return faces(state).stream().allMatch(face -> MultifaceBlock.canAttachTo(level, pos, face));
	}

	@Override
	protected BlockState rotate(final BlockState state, final Rotation rotation) {
		BlockState turned = state;
		for (Direction face : Direction.values()) {
			turned = turned.setValue(FACES.get(rotation.rotate(face)), state.getValue(FACES.get(face)));
		}

		return turned;
	}

	@Override
	protected BlockState mirror(final BlockState state, final Mirror mirror) {
		BlockState turned = state;
		for (Direction face : Direction.values()) {
			turned = turned.setValue(FACES.get(mirror.mirror(face)), state.getValue(FACES.get(face)));
		}

		return turned;
	}

	// ---- 놓기와 떼기 ----

	void add(final Level level, final BlockPos pos, final Direction face, final Strand strand) {
		level.setBlock(pos, this.withFace(level.getBlockState(pos), face, true), Block.UPDATE_ALL);
		if (level.getBlockEntity(pos) instanceof CopperWireBlockEntity wire) {
			wire.put(face, strand);
		}

		if (level instanceof ServerLevel server) {
			WireNetwork.changed(server, pos, List.of(face));
		}
	}

	/** 한 면의 전선만 뗀다. 마지막 면이면 칸이 빈다. */
	void remove(final ServerLevel level, final BlockPos pos, final Direction face, final boolean drop) {
		if (!(level.getBlockEntity(pos) instanceof CopperWireBlockEntity wire) || wire.strand(face) == null) {
			return;
		}

		if (drop) {
			popResource(level, pos, WireItem.stackOf(wire.strand(face)));
		}

		BlockState left = this.withFace(level.getBlockState(pos), face, false);
		if (faces(left).isEmpty()) {
			level.removeBlock(pos, false);
			return;
		}

		wire.put(face, null);
		level.setBlock(pos, left, Block.UPDATE_ALL);
		this.updateBeyond(level, pos, List.of(face));
		WireNetwork.changed(level, pos, List.of(face));
	}

	/** 여러 면이 붙은 칸을 부수면 겨눈 면만 떼고, 나머지는 남긴다. */
	public static boolean breakOneFace(final Level level, final Player player, final BlockPos pos, final BlockState state) {
		if (!(state.getBlock() instanceof CopperWireBlock block) || faces(state).size() < 2) {
			return false;
		}

		if (!(player.pick(player.blockInteractionRange() + 1, 1, false) instanceof BlockHitResult hit) || !hit.getBlockPos().equals(pos)) {
			return false;
		}

		Direction face = faceAt(level, pos, hit.getLocation());
		if (face == null) {
			return false;
		}

		level.levelEvent(player, LevelEvent.PARTICLES_AND_SOUND_DESTROY_BLOCK, pos, Block.getId(state));
		if (level instanceof ServerLevel server) {
			block.remove(server, pos, face, !player.hasInfiniteMaterials());
		} else {
			((CopperWireBlockEntity)level.getBlockEntity(pos)).put(face, null);
			level.setBlock(pos, block.withFace(state, face, false), Block.UPDATE_ALL_IMMEDIATE);
		}

		return true;
	}

	@Override
	protected List<ItemStack> getDrops(final BlockState state, final LootParams.Builder params) {
		List<ItemStack> drops = new ArrayList<>();
		if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof CopperWireBlockEntity wire) {
			for (Direction face : faces(state)) {
				Strand strand = wire.strand(face);
				if (strand != null) {
					drops.add(WireItem.stackOf(strand));
				}
			}
		}

		return drops;
	}

	@Override
	protected ItemStack getCloneItemStack(final LevelReader level, final BlockPos pos, final BlockState state, final boolean includeData) {
		return faces(state).stream()
			.map(face -> WireNetwork.strandAt(level, pos, face))
			.filter(strand -> strand != null)
			.findFirst()
			.map(WireItem::stackOf)
			.orElseGet(() -> new ItemStack(this));
	}

	@Override
	protected void affectNeighborsAfterRemoval(final BlockState state, final ServerLevel level, final BlockPos pos, final boolean movedByPiston) {
		this.updateBeyond(level, pos, faces(state));
		WireNetwork.changed(level, pos, faces(state));
		// 전선을 곧바로 다른 블록으로 바꾸면 옆에는 전선이 보낸 알림만 가므로, 새 블록의 신호를 여기서 읽게 한다
		for (Direction direction : Direction.values()) {
			BlockPos beside = pos.relative(direction);
			if (level.isLoaded(beside) && hasAnyFace(level.getBlockState(beside))) {
				WireNetwork.neighbourChanged(level, beside);
			}
		}
	}

	/** 떼어 낸 전선이 받침 블록을 거쳐 켜 두었던 것들에게 알린다. */
	private void updateBeyond(final ServerLevel level, final BlockPos pos, final List<Direction> faces) {
		for (Direction direction : Direction.values()) {
			BlockPos beside = pos.relative(direction);
			if (faces.stream().anyMatch(face -> direction != face.getOpposite()) && level.getBlockState(beside).isRedstoneConductor(level, beside)) {
				level.updateNeighborsAt(beside, this, null);
			}
		}
	}

	@Override
	protected void neighborChanged(
		final BlockState state, final Level level, final BlockPos pos, final Block block, final @Nullable Orientation orientation, final boolean movedByPiston
	) {
		if (!(level instanceof ServerLevel server)) {
			return;
		}

		for (Direction face : faces(state)) {
			if (!canHold(level, pos, face)) {
				this.remove(server, pos, face, true);
			}
		}

		// 전선끼리는 신호를 함께 계산하므로 전선이 보낸 알림에는 답하지 않는다
		if (block != this) {
			WireNetwork.neighbourChanged(server, pos);
		}
	}

	// ---- 신호 ----

	@Override
	protected boolean isSignalSource(final BlockState state) {
		return !muted;
	}

	@Override
	protected boolean shouldRedstoneWireConnectTo(final BlockState state, final BlockGetter level, final BlockPos pos, final @Nullable Direction direction) {
		return false;
	}

	@Override
	protected int getSignal(final BlockState state, final BlockGetter level, final BlockPos pos, final Direction direction) {
		if (muted) {
			return 0;
		}

		Direction side = direction.getOpposite();
		int best = 0;
		for (Direction face : faces(state)) {
			Strand strand = WireNetwork.strandAt(level, pos, face);
			if (strand != null && (side == face || Strand.has(strand.arms, side))) {
				best = Math.max(best, strand.strength());
			}
		}

		return best;
	}

	@Override
	protected int getDirectSignal(final BlockState state, final BlockGetter level, final BlockPos pos, final Direction direction) {
		return this.getSignal(state, level, pos, direction);
	}

	// ---- 피복, 밀랍, 녹 ----

	@Override
	protected InteractionResult useItemOn(
		final ItemStack stack, final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand, final BlockHitResult hit
	) {
		Direction face = faceAt(level, pos, hit.getLocation());
		Strand strand = face == null ? null : WireNetwork.strandAt(level, pos, face);
		if (strand == null || !player.mayBuild()) {
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}

		if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof WoolCarpetBlock carpet) {
			return this.coat(level, player, stack, new WireNetwork.Node(pos, face), carpet);
		}

		if (stack.is(Items.HONEYCOMB)) {
			if (strand.coat != null || strand.waxed) {
				return InteractionResult.FAIL;
			}

			strand.waxed = true;
			this.finish(level, player, pos, face, LevelEvent.PARTICLES_WAX_ON, SoundEvents.HONEYCOMB_WAX_ON);
			stack.consume(1, player);
			return InteractionResult.SUCCESS;
		}

		if (stack.is(ItemTags.AXES)) {
			if (strand.coat != null || !strand.waxed && strand.age == WeatherState.UNAFFECTED) {
				return InteractionResult.FAIL;
			}

			if (strand.waxed) {
				strand.waxed = false;
				this.finish(level, player, pos, face, LevelEvent.PARTICLES_WAX_OFF, SoundEvents.AXE_WAX_OFF);
			} else {
				strand.age = strand.age.previous();
				this.finish(level, player, pos, face, LevelEvent.PARTICLES_SCRAPE, SoundEvents.AXE_SCRAPE);
			}

			stack.hurtAndBreak(1, player, hand);
			return InteractionResult.SUCCESS;
		}

		if (stack.is(ConventionalItemTags.SHEAR_TOOLS)) {
			if (strand.coat == null) {
				return InteractionResult.FAIL;
			}

			strand.coat = null;
			this.finish(level, player, pos, face, 0, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.SHEEP_SHEAR));
			stack.hurtAndBreak(1, player, hand);
			return InteractionResult.SUCCESS;
		}

		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	/** 겨눈 전선부터 이어진 순서로 여덟 칸까지 피복을 씌운다. */
	private InteractionResult coat(final Level level, final Player player, final ItemStack carpet, final WireNetwork.Node start, final WoolCarpetBlock cover) {
		List<WireNetwork.Node> targets = WireNetwork.bareStrands(level, start, STRANDS_PER_CARPET);
		if (targets.isEmpty()) {
			return InteractionResult.FAIL;
		}

		for (WireNetwork.Node target : targets) {
			Strand strand = WireNetwork.strandAt(level, target.pos(), target.face());
			strand.coat = cover.getColor();
			strand.waxed = false;
			((CopperWireBlockEntity)level.getBlockEntity(target.pos())).changed();
		}

		if (level instanceof ServerLevel server) {
			targets.forEach(target -> WireNetwork.changed(server, target.pos(), List.of(target.face())));
		}

		cover.defaultBlockState().getSounds(level).placeSound().ifPresent(sound -> level.playSound(player, start.pos(), sound, SoundSource.BLOCKS, 1, 1));
		carpet.consume(1, player);
		return InteractionResult.SUCCESS;
	}

	private void finish(final Level level, final Player player, final BlockPos pos, final Direction face, final int particles, final Holder<SoundEvent> sound) {
		((CopperWireBlockEntity)level.getBlockEntity(pos)).changed();
		if (level instanceof ServerLevel server) {
			WireNetwork.changed(server, pos, List.of(face));
		}

		if (particles != 0) {
			level.levelEvent(player, particles, pos, 0);
		}

		level.playSound(player, pos, sound, SoundSource.BLOCKS, 1, 1);
	}

	@Override
	protected boolean isRandomlyTicking(final BlockState state) {
		return true;
	}

	@Override
	protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource random) {
		for (Direction face : faces(state)) {
			Strand strand = WireNetwork.strandAt(level, pos, face);
			if (strand != null && strand.canRust() && random.nextFloat() < RUST_CHANCE && random.nextFloat() < rustChance(level, pos, face, strand.age)) {
				strand.age = strand.age.next();
				((CopperWireBlockEntity)level.getBlockEntity(pos)).changed();
				WireNetwork.changed(level, pos, List.of(face));
			}
		}
	}

	/** 바닐라 {@link ChangeOverTimeBlock}의 계산. 가까이에 덜 녹슨 구리가 있으면 녹슬지 않는다. */
	static float rustChance(final Level level, final BlockPos pos, final Direction face, final WeatherState age) {
		int same = 0;
		int older = 0;
		for (BlockPos near : BlockPos.withinManhattan(pos, RUST_DISTANCE)) {
			BlockState state = level.getBlockState(near);
			List<WeatherState> ages = new ArrayList<>();
			if (state.getBlock() instanceof CopperWireBlock) {
				for (Direction other : faces(state)) {
					Strand strand = WireNetwork.strandAt(level, near, other);
					if (strand != null && strand.coat == null && !strand.waxed && !(other == face && near.equals(pos))) {
						ages.add(strand.age);
					}
				}
			} else if (state.getBlock() instanceof ChangeOverTimeBlock<?> copper && copper.getAge() instanceof WeatherState other) {
				ages.add(other);
			}

			for (WeatherState other : ages) {
				if (other.compareTo(age) < 0) {
					return 0;
				}

				if (other == age) {
					same++;
				} else {
					older++;
				}
			}
		}

		float share = (float)(older + 1) / (older + same + 1);
		return share * share * (age == WeatherState.UNAFFECTED ? 0.75F : 1);
	}

	// ---- 기기와 잇기 ----

	@Override
	protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit) {
		Direction face = faceAt(level, pos, hit.getLocation());
		if (face == null || !player.mayBuild() || !player.getMainHandItem().isEmpty()) {
			return InteractionResult.PASS;
		}

		if (level instanceof ServerLevel server) {
			Linking.pick(server, player, new WireNetwork.Node(pos, face));
		}

		return InteractionResult.SUCCESS;
	}
}
