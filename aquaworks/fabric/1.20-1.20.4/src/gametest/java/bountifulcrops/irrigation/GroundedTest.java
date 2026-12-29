package bountifulcrops.irrigation;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Arrays;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.world.level.block.Blocks;

/** 1.21.4까지의 시험은 높이 0이 시험장 바닥보다 한 칸 낮다. 26.x의 시험과 같은 자리를 쓰도록 한 칸 올리고, 빈 바닥을 돌로 채운다. */
interface GroundedTest extends FabricGameTest {
	@Override
	default void invokeTestMethod(final GameTestHelper context, final Method method) {
		try {
			// 배포용 게임에서는 이름이 달라서 형식으로 찾는다
			Field info = Arrays.stream(GameTestHelper.class.getDeclaredFields()).filter(field -> field.getType() == GameTestInfo.class).findFirst().orElseThrow();
			info.setAccessible(true);
			GameTestHelper test = new GameTestHelper((GameTestInfo)info.get(context)) {
				@Override
				public BlockPos absolutePos(final BlockPos pos) {
					return super.absolutePos(pos.above());
				}
			};
			for (BlockPos floor : BlockPos.betweenClosed(0, -1, 0, 7, -1, 7)) {
				if (test.getBlockState(floor).isAir()) {
					test.setBlock(floor.immutable(), Blocks.STONE);
				}
			}
			method.invoke(this, test);
		} catch (InvocationTargetException e) {
			throw e.getCause() instanceof RuntimeException cause ? cause : new IllegalStateException(e.getCause());
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
