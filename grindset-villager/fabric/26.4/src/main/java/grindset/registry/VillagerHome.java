package grindset.registry;

import net.minecraft.world.entity.npc.villager.Villager;

/** 등록증으로 주민을 등록할 수 있는 블록. 등록한 주민은 {@link SimpleLife}로 지낸다. */
public interface VillagerHome {
	/** 이 블록에 등록할 수 있는 주민인지. 등록한 뒤에 거짓이 되면 등록이 풀린다. */
	boolean accepts(Villager villager);

	/** 등록할 수 있는 주민 수. */
	int limit();

	/** 주민이 이만큼 안에 있으면 돌아오게 하지 않는다. */
	default int roam() {
		return SimpleLife.RANGE;
	}

	/** 쉬는 동안에도 재입고하는지. */
	default boolean restocks() {
		return false;
	}
}
