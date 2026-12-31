package grindset;

import com.mojang.serialization.MapCodec;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import org.jspecify.annotations.Nullable;

/** 26.1부터 26.3까지 부르는 방법이 다른 것. */
public final class Game {
	private Game() {
	}

	/** 이 모드의 블록이 함께 쓰는 성질. 피스톤으로 옮기면 등록이 모두 풀리므로 밀리지 않게 한다. 밀리지 않는다는 뜻의 이름이 26.3에서 바뀌었다. */
	public static BlockBehaviour.Properties blockProperties() {
		PushReaction still = Stream.of(PushReaction.values()).filter(one -> one.name().equals("IMMOVEABLE") || one.name().equals("BLOCK")).findFirst().orElseThrow();
		return BlockBehaviour.Properties.ofFullCopy(Blocks.LOOM).noOcclusion().pushReaction(still);
	}

	/** 26.1에서는 만드는 함수가 숨겨져 있다. */
	@SuppressWarnings("unchecked")
	public static <T extends BlockEntity> BlockEntityType<T> blockEntity(final BlockEntityType.BlockEntitySupplier<T> factory, final Block block) {
		try {
			Constructor<?> make = Stream.of(BlockEntityType.class.getDeclaredConstructors()).filter(one -> one.getParameterCount() == 2).findFirst().orElseThrow();
			make.setAccessible(true);
			return (BlockEntityType<T>)make.newInstance(factory, Set.of(block));
		} catch (InvocationTargetException | InstantiationException | IllegalAccessException exception) {
			throw new IllegalStateException(exception);
		}
	}

	public static boolean isBed(final Holder<PoiType> type) {
		return type.is(PoiTypes.HOME);
	}

	public static @Nullable IronGolem golem(final ServerLevel level) {
		return (IronGolem)BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("iron_golem")).create(level, EntitySpawnReason.MOB_SUMMONED);
	}

	public static void playPlantSound(final ServerLevel level, final BlockPos pos) {
		SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.withDefaultNamespace("item.crop.plant"));
		level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
	}

	/** 내용물이 있는 블록. */
	public abstract static class EntityBlock extends BaseEntityBlock {
		protected EntityBlock(final BlockBehaviour.Properties properties) {
			super(properties);
		}

		/** 26.2까지는 모든 블록에 있어야 한다. */
		protected MapCodec<? extends BaseEntityBlock> codec() {
			return MapCodec.unit(this);
		}
	}

	/** 재료나 결과를 두는 칸. */
	public static class WorkSlot extends Slot {
		public WorkSlot(final Container container, final int slot, final int x, final int y, final boolean result) {
			super(container, slot, x, y);
		}
	}
}
