package coppercircuits.wire;

import java.util.function.UnaryOperator;
import net.minecraft.core.Direction;

/** 구조물을 돌리거나 뒤집어 놓을 때, 블록 상태와 함께 저장한 방향도 돌려야 하는 블록 엔티티. 바닐라는 블록 상태만 돌린다. */
public interface Turnable {
	/** @param turn 저장할 때의 방향을 놓은 뒤의 방향으로 바꾼다 */
	void turn(UnaryOperator<Direction> turn);
}
