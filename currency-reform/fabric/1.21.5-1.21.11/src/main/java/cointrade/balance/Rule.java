package cointrade.balance;

import java.lang.reflect.Method;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRules;

/** 이 모드가 더하는 게임 규칙. 1.21.10까지는 게임 규칙의 형식이 달라서 게임 안의 이름으로 찾아 부른다. */
public final class Rule<T> {
	private static final boolean OLD = isOld();
	private static final String OLD_API = "net.fabricmc.fabric.api.gamerule.v1.";
	private final Object key;
	/** 옛 게임에서 값을 읽는 함수와 값을 바꾸는 함수. */
	private final String getter;
	private final String setter;

	private Rule(final Object key, final String getter, final String setter) {
		this.key = key;
		this.getter = getter;
		this.setter = setter;
	}

	public static Rule<Boolean> ofBoolean(final Identifier id, final boolean usual) {
		return new Rule<>(OLD ? old(id, "createBooleanRule", usual) : GameRuleBuilder.forBoolean(usual).category(GameRuleCategory.MOBS).buildAndRegister(id), "method_8355", "method_20758");
	}

	public static Rule<Integer> ofInteger(final Identifier id, final int usual, final int least, final int most) {
		return new Rule<>(OLD ? old(id, "createIntRule", usual, least, most) : GameRuleBuilder.forInteger(usual).range(least, most).category(GameRuleCategory.MOBS).buildAndRegister(id), "method_8356", "method_35236");
	}

	@SuppressWarnings("unchecked")
	public T get(final ServerLevel level) {
		GameRules rules = level.getGameRules();
		return OLD ? (T)call(rules, this.getter, this.key) : rules.get((GameRule<T>)this.key);
	}

	@SuppressWarnings("unchecked")
	public void set(final MinecraftServer server, final T value) {
		GameRules rules = server.overworld().getGameRules();
		if (OLD) {
			call(call(rules, "method_20746", this.key), this.setter, value, server);
		} else {
			rules.set((GameRule<T>)this.key, value, server);
		}
	}

	private static boolean isOld() {
		try {
			Class.forName(OLD_API + "GameRuleFactory");
			return true;
		} catch (ClassNotFoundException e) {
			return false;
		}
	}

	private static Object old(final Identifier id, final String factory, final Object... usual) {
		try {
			Object type = callStatic(Class.forName(OLD_API + "GameRuleFactory"), factory, usual);
			Method register = Stream.of(Class.forName(OLD_API + "GameRuleRegistry").getMethods()).filter(method -> method.getName().equals("register") && method.getParameterTypes()[1].isEnum()).findFirst().orElseThrow();
			return register.invoke(null, id.toString(), register.getParameterTypes()[1].getField("field_24095").get(null), type);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}

	private static Object callStatic(final Class<?> owner, final String name, final Object... args) throws ReflectiveOperationException {
		return Stream.of(owner.getMethods()).filter(method -> method.getName().equals(name) && method.getParameterCount() == args.length && Stream.of(method.getParameterTypes()).allMatch(Class::isPrimitive)).findFirst().orElseThrow().invoke(null, args);
	}

	private static Object call(final Object owner, final String name, final Object... args) {
		try {
			return Stream.of(owner.getClass().getMethods()).filter(method -> method.getName().equals(name) && method.getParameterCount() == args.length).findFirst().orElseThrow().invoke(owner, args);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
	}
}
