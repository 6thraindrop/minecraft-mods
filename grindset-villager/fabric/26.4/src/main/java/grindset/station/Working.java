package grindset.station;

import net.minecraft.server.level.ServerLevel;

/** 등록한 주민이 있는 동안 일하는 블록. */
interface Working {
	void tick(ServerLevel level);

	/** 지금 하고 있는 일이나 멈춘 까닭. */
	StationBlockEntity.Status status(ServerLevel level);
}
