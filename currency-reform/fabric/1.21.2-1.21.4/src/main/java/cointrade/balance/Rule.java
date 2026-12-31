package cointrade.balance;

import java.util.function.Function;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleFactory;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;

/** 이 모드가 더하는 게임 규칙. */
public final class Rule<T> {
	private final Function<GameRules, T> getter;
	private final Setter<T> setter;

	private Rule(final Function<GameRules, T> getter, final Setter<T> setter) {
		this.getter = getter;
		this.setter = setter;
	}

	public static Rule<Boolean> ofBoolean(final ResourceLocation id, final boolean usual) {
		GameRules.Key<GameRules.BooleanValue> key = GameRuleRegistry.register(id.toString(), GameRules.Category.MOBS, GameRuleFactory.createBooleanRule(usual));
		return new Rule<>(rules -> rules.getRule(key).get(), (rules, value, server) -> rules.getRule(key).set(value, server));
	}

	public static Rule<Integer> ofInteger(final ResourceLocation id, final int usual, final int least, final int most) {
		GameRules.Key<GameRules.IntegerValue> key = GameRuleRegistry.register(id.toString(), GameRules.Category.MOBS, GameRuleFactory.createIntRule(usual, least, most));
		return new Rule<>(rules -> rules.getRule(key).get(), (rules, value, server) -> rules.getRule(key).set(value, server));
	}

	/** 1.21.2부터는 월드에서 규칙을 바로 꺼내지 못해서 서버에서 꺼낸다. */
	public T get(final ServerLevel level) {
		return this.getter.apply(level.getServer().getGameRules());
	}

	public void set(final MinecraftServer server, final T value) {
		this.setter.set(server.getGameRules(), value, server);
	}

	private interface Setter<T> {
		void set(GameRules rules, T value, MinecraftServer server);
	}
}
