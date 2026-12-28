package bountifulcrops.cooking;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.gamerules.GameRules;

/** 도축칼로 잡은 동물은 바닐라 고기에 더해 부위를 준다. 부위마다의 확률은 loot_table/butchering에 있다. */
final class Butchering {
	static final TagKey<Item> KNIVES = TagKey.create(Registries.ITEM, BountifulCooking.id("butcher_knives"));

	private Butchering() {
	}

	static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register(Butchering::dropCuts);
	}

	private static void dropCuts(final LivingEntity animal, final DamageSource source) {
		Identifier type = BuiltInRegistries.ENTITY_TYPE.getKey(animal.getType());
		if (
			animal.level() instanceof ServerLevel level
				&& type.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)
				&& !animal.isBaby()
				&& level.getGameRules().get(GameRules.MOB_DROPS)
				// 화살이나 늑대가 잡은 것은 칼을 들고 있어도 도축이 아니다
				&& source.getDirectEntity() instanceof Player player
				&& player.getMainHandItem().is(KNIVES)
		) {
			// 표가 없는 동물은 빈 표가 나온다
			animal.dropFromLootTable(level, source, true, ResourceKey.create(Registries.LOOT_TABLE, BountifulCooking.id("butchering/" + type.getPath())));
		}
	}
}
