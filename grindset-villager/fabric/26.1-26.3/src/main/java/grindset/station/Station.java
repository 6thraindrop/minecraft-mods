package grindset.station;

import grindset.registry.Job;
import grindset.registry.RegistryBook;
import grindset.registry.SimpleLife;
import grindset.registry.SimpleLiving;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.Vec3;

/** 주민을 등록해 일을 맡기는 블록의 종류. */
public enum Station {
	GUARD_POST("guard_post", 3),
	GRANARY("granary", 8),
	FAMILY_HOME("family_home", 2);

	/** 농부 한 명이 자기 퇴비통에서 사방으로 이만큼을 맡는다. 15×15칸이다. */
	public static final int FIELD = 7;
	public final String id;
	public final int limit;

	Station(final String id, final int limit) {
		this.id = id;
		this.limit = limit;
	}

	boolean accepts(final Villager villager) {
		return this == GRANARY ? Job.FARMER.isJobOf(villager) : !villager.isBaby();
	}

	/** 일을 시작하는 데 필요한 주민 수. */
	int needed() {
		return this == GRANARY ? 1 : this.limit;
	}

	/** 농부는 블록에서 16칸 떨어진 퇴비통의 밭 모서리까지 갈 수 있어야 한다. */
	int roam() {
		return this == GRANARY ? SimpleLife.RANGE + (int)Math.ceil(FIELD * Math.sqrt(2)) + 2 : SimpleLife.RANGE;
	}

	/** 등록했고, 돌아와 있고, 겁먹지 않은 주민. */
	List<Villager> residents(final ServerLevel level, final BlockPos pos) {
		int roam = this.roam();
		return RegistryBook.get(level.getServer()).members(GlobalPos.of(level.dimension(), pos)).stream()
			.map(member -> level.getEntity(member.id()) instanceof Villager villager && villager.isAlive() ? villager : null)
			.filter(Objects::nonNull)
			.filter(villager -> villager.distanceToSqr(Vec3.atCenterOf(pos)) <= roam * roam && ((SimpleLiving)villager).grindset$life().isResting())
			.toList();
	}
}
