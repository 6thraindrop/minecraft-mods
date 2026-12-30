package bountifulcrops.cooking;

import java.lang.reflect.Method;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerLevel;

/** 동물이 전리품을 떨어뜨리는지 정하는 게임 규칙. 1.21.11에서 클래스와 읽는 함수가 모두 바뀌었다. */
final class GameRule {
	private GameRule() {
	}

	static boolean dropsLoot(final ServerLevel level) {
		try {
			// 1.21.10까지 참거짓 규칙을 읽던 함수
			Class<?> rules = Class.forName("net.minecraft.class_1928");
			Method read = Stream.of(rules.getMethods()).filter(method -> method.getName().equals("method_8355") && method.getParameterCount() == 1).findFirst().orElse(null);
			if (read == null) {
				return NewGameRule.dropsLoot(level);
			}
			Object all = Stream.of(ServerLevel.class.getMethods()).filter(method -> method.getReturnType() == rules && method.getParameterCount() == 0).findFirst().orElseThrow().invoke(level);
			return (boolean)read.invoke(all, rules.getField("field_19391").get(null));
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
