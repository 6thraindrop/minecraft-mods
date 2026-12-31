package grindset.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import grindset.village.FastVillager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.schedule.Activity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 주민의 두뇌가 매 틱 두 번씩 겹겹의 표를 훑지 않도록, 행동을 바닐라와 같은 순서의 배열로 펴 둔다. 다른 몹은 그대로 둔다. */
@Mixin(Brain.class)
abstract class BrainMixin<E extends LivingEntity> {
	@Shadow
	@Final
	private Map<Integer, Map<Activity, Set<BehaviorControl<? super E>>>> availableBehaviorsByPriority;
	@Shadow
	@Final
	private Set<Activity> activeActivities;
	/** 활동마다 그 활동의 행동들. 행동이 더해지거나 지워지면 다시 만든다. */
	@Unique
	private @Nullable List<Map.Entry<Activity, BehaviorControl<? super E>[]>> grindset$flat;

	@Inject(method = {"addActivity(Lnet/minecraft/world/entity/schedule/Activity;Lcom/google/common/collect/ImmutableList;Ljava/util/Set;Ljava/util/Set;)V", "removeAllBehaviors"}, at = @At("HEAD"))
	private void grindset$forget(final CallbackInfo info) {
		this.grindset$flat = null;
	}

	@Unique
	@SuppressWarnings("unchecked")
	private List<Map.Entry<Activity, BehaviorControl<? super E>[]>> grindset$flat() {
		if (this.grindset$flat == null) {
			List<Map.Entry<Activity, BehaviorControl<? super E>[]>> flat = new ArrayList<>();
			for (Map<Activity, Set<BehaviorControl<? super E>>> byActivity : this.availableBehaviorsByPriority.values()) {
				byActivity.forEach((activity, behaviors) -> flat.add(Map.entry(activity, behaviors.toArray(new BehaviorControl[0]))));
			}

			this.grindset$flat = flat;
		}

		return this.grindset$flat;
	}

	@WrapMethod(method = "startEachNonRunningBehavior")
	private void grindset$start(final ServerLevel level, final E body, final Operation<Void> original) {
		if (!FastVillager.enabled || !(body instanceof Villager)) {
			original.call(level, body);
			return;
		}

		long time = level.getGameTime();
		List<Map.Entry<Activity, BehaviorControl<? super E>[]>> flat = this.grindset$flat();
		for (int i = 0; i < flat.size(); i++) {
			if (this.activeActivities.contains(flat.get(i).getKey())) {
				for (BehaviorControl<? super E> behavior : flat.get(i).getValue()) {
					if (behavior.getStatus() == Behavior.Status.STOPPED) {
						behavior.tryStart(level, body, time);
					}
				}
			}
		}
	}

	@WrapMethod(method = "tickEachRunningBehavior")
	private void grindset$tick(final ServerLevel level, final E body, final Operation<Void> original) {
		if (!FastVillager.enabled || !(body instanceof Villager)) {
			original.call(level, body);
			return;
		}

		// 바닐라처럼 먼저 모두 모은 뒤에 움직인다. 앞의 행동이 뒤의 행동을 켜거나 끌 수 있다.
		long time = level.getGameTime();
		List<Map.Entry<Activity, BehaviorControl<? super E>[]>> flat = this.grindset$flat();
		List<BehaviorControl<? super E>> running = new ArrayList<>();
		for (int i = 0; i < flat.size(); i++) {
			for (BehaviorControl<? super E> behavior : flat.get(i).getValue()) {
				if (behavior.getStatus() == Behavior.Status.RUNNING) {
					running.add(behavior);
				}
			}
		}

		for (BehaviorControl<? super E> behavior : running) {
			behavior.tickOrStop(level, body, time);
		}
	}
}
