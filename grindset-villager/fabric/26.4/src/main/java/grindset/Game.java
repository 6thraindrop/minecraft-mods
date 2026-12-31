package grindset;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypeIds;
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

/** 버전마다 부르는 방법이 다른 것. 26.1~26.3용은 26.3 폴더에 따로 있다. */
public final class Game {
	private Game() {
	}

	/** 이 모드의 블록이 함께 쓰는 성질. 피스톤으로 옮기면 등록이 모두 풀리므로 밀리지 않게 한다. */
	public static BlockBehaviour.Properties blockProperties() {
		return BlockBehaviour.Properties.ofFullCopy(Blocks.LOOM).noOcclusion().pushReaction(PushReaction.IMMOVEABLE);
	}

	public static <T extends BlockEntity> BlockEntityType<T> blockEntity(final BlockEntityType.BlockEntitySupplier<T> factory, final Block block) {
		return new BlockEntityType<>(factory, Set.of(block));
	}

	public static boolean isBed(final Holder<PoiType> type) {
		return type.is(PoiTypeIds.HOME);
	}

	public static @Nullable IronGolem golem(final ServerLevel level) {
		return EntityTypes.IRON_GOLEM.create(level, EntitySpawnReason.MOB_SUMMONED);
	}

	public static void playPlantSound(final ServerLevel level, final BlockPos pos) {
		level.playSound(null, pos, SoundEvents.CROP_PLANTED.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
	}

	/** 내용물이 있는 블록. */
	public abstract static class EntityBlock extends BaseEntityBlock {
		protected EntityBlock(final BlockBehaviour.Properties properties) {
			super(properties);
		}
	}

	/** 재료나 결과를 두는 칸. */
	public static class WorkSlot extends Slot {
		public WorkSlot(final Container container, final int slot, final int x, final int y, final boolean result) {
			super(container, slot, x, y, result ? Slot.Section.RESULT : Slot.Section.INPUT);
		}
	}
}
