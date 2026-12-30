package bountifulcrops.cooking;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** 도축칼로 잡은 동물은 바닐라 고기에 더해 부위를 준다. 부위마다의 확률은 loot_table/butchering에 있다. */
final class Butchering {
	static final TagKey<Item> KNIVES = TagKey.create(Registries.ITEM, BountifulCooking.id("butcher_knives"));

	private Butchering() {
	}

	static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register(Butchering::dropCuts);
	}

	private static void dropCuts(final LivingEntity animal, final DamageSource source) {
		ResourceLocation type = BuiltInRegistries.ENTITY_TYPE.getKey(animal.getType());
		if (
			Game.level(animal) instanceof ServerLevel level
				&& type.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE)
				&& !animal.isBaby()
				&& Game.dropsLoot(level)
				// 화살이나 늑대가 잡은 것은 칼을 들고 있어도 도축이 아니다
				&& source.getDirectEntity() instanceof Player player
				&& player.getMainHandItem().is(KNIVES)
		) {
			// 표가 없는 동물은 빈 표가 나온다
			LootParams params = new LootParams.Builder(level)
				.withParameter(LootContextParams.THIS_ENTITY, animal)
				.withParameter(LootContextParams.ORIGIN, new Vec3(animal.getX(), animal.getY(), animal.getZ()))
				.withParameter(LootContextParams.DAMAGE_SOURCE, source)
				.withParameter(LootContextParams.ATTACKING_ENTITY, player)
				.withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
				.create(LootContextParamSets.ENTITY);
			Game.lootTable(level.getServer(), BountifulCooking.id("butchering/" + type.getPath())).getRandomItems(params).forEach(stack -> Game.drop(level, animal, stack));
		}
	}
}
